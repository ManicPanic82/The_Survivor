package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.CapabilitySnapshot
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.KnowledgeHit
import com.manicpanic82.survivor.domain.ProvenanceRecorder
import com.manicpanic82.survivor.domain.SafetyContext
import com.manicpanic82.survivor.domain.SafetyDecision
import com.manicpanic82.survivor.domain.SafetySupervisor

enum class ArgType { STRING, INT, DOUBLE, BOOLEAN }

data class ToolDefinition(
    val id: String,
    val version: String,
    val description: String,
    val requiredArgs: Set<String> = emptySet(),
    val argTypes: Map<String, ArgType> = emptyMap(),
    val consequential: Boolean = false,
    val timeoutMs: Long = 5_000L,
)

sealed class ValidationResult {
    data class Validated(
        val def: ToolDefinition,
        val args: Map<String, Any?> = emptyMap(),
    ) : ValidationResult()

    data class Invalid(val reason: String) : ValidationResult()
    data class ConfirmationRequired(val def: ToolDefinition) : ValidationResult()
}

/**
 * Schema validator. Consequential tools return ConfirmationRequired only AFTER schema passes,
 * so malformed consequential calls are Invalid (never a confirm prompt for bad input).
 */
object ToolValidator {
    fun validate(def: ToolDefinition, args: Map<String, Any?>): ValidationResult {
        for (name in def.requiredArgs) {
            if (args[name] == null) return ValidationResult.Invalid("missing required arg '$name' for ${def.id}")
        }
        for ((name, type) in def.argTypes) {
            val v = args[name] ?: continue
            val ok = when (type) {
                ArgType.STRING -> v is String
                ArgType.INT -> v is Int || v is Long
                ArgType.DOUBLE -> v is Double || v is Float || v is Int || v is Long
                ArgType.BOOLEAN -> v is Boolean
            }
            if (!ok) return ValidationResult.Invalid("arg '$name' for ${def.id} must be $type, was ${v::class.simpleName}")
        }
        return if (def.consequential) ValidationResult.ConfirmationRequired(def)
        else ValidationResult.Validated(def, args)
    }
}

fun interface ToolExecutor {
    suspend fun execute(validated: ValidationResult.Validated): AppResult<String>
}

sealed class ToolOutcome {
    data class Executed(val result: String) : ToolOutcome()
    data class Denied(val reason: String) : ToolOutcome()
    data class ConfirmationRequired(val toolId: String) : ToolOutcome()
}

/**
 * Pipeline: schema -> (consequential needs confirm) -> SafetySupervisor veto (unknown tool Deny)
 * -> executor (exactly once) -> provenance recorded on success only.
 * Schema/confirm/deny paths never call the executor.
 */
class ToolPipeline(
    private val definitions: Map<String, ToolDefinition>,
    private val executors: Map<String, ToolExecutor>,
    private val provenance: ProvenanceRecorder,
) {
    val knownToolIds: Set<String> get() = definitions.keys

    suspend fun execute(def: ToolDefinition, args: Map<String, Any?> = emptyMap(), confirmed: Boolean = false): ToolOutcome {
        val validation = ToolValidator.validate(def, args)
        when (validation) {
            is ValidationResult.Invalid -> return ToolOutcome.Denied(validation.reason)
            is ValidationResult.ConfirmationRequired -> if (!confirmed) return ToolOutcome.ConfirmationRequired(def.id)
            is ValidationResult.Validated -> Unit
        }
        val decision = SafetySupervisor.evaluateTool(
            SafetyContext.ToolExecution(toolId = def.id, consequential = def.consequential), knownToolIds,
        )
        if (decision is SafetyDecision.Deny) return ToolOutcome.Denied(decision.reason)
        val executor = executors[def.id] ?: return ToolOutcome.Denied("no executor registered for '${def.id}'")
        val validated = ValidationResult.Validated(def, args)
        return when (val result = executor.execute(validated)) {
            is AppResult.Success -> {
                provenance.record("tool:${def.id}@${def.version}")
                ToolOutcome.Executed(result.data)
            }
            is AppResult.Failure -> ToolOutcome.Denied("executor failed for '${def.id}': ${result.error.message}")
        }
    }
}

/** Built-in tool definitions (Stage 3): read-only/proposal tools only — no privileged real actions. */
object BuiltInTools {
    val readinessSnapshot = ToolDefinition(
        id = "readiness.snapshot", version = "1", description = "Return the current capability/readiness snapshot summary.",
    )
    val knowledgeSearch = ToolDefinition(
        id = "knowledge.search", version = "1", description = "Search stored local knowledge by text.",
        requiredArgs = setOf("query"), argTypes = mapOf("query" to ArgType.STRING),
    )
    /** Proposal-only: returns proposed tasks; persistence stays with the repository/UI. */
    val situationProposeTasks = ToolDefinition(
        id = "situation.proposeTasks", version = "1", description = "Return proposed tasks for the active situation (does not persist).",
        requiredArgs = setOf("situationId"), argTypes = mapOf("situationId" to ArgType.STRING),
    )

    val definitions: Map<String, ToolDefinition> =
        listOf(readinessSnapshot, knowledgeSearch, situationProposeTasks).associateBy { it.id }

    fun executorsFor(
        capabilityProvider: () -> CapabilitySnapshot,
        searchProvider: suspend (String) -> List<KnowledgeHit>,
    ): Map<String, ToolExecutor> = mapOf(
        readinessSnapshot.id to ToolExecutor {
            val s = capabilityProvider()
            AppResult.Success(
                "modelInstalled=${s.modelInstalled} knowledge=${s.knowledgePackPresent}/${s.knowledgePackValid} maps=${s.mapsPresent} battery=${s.batteryPercent}%",
            )
        },
        knowledgeSearch.id to ToolExecutor { v ->
            val q = v.args["query"] as? String ?: return@ToolExecutor AppResult.Failure(DomainError.ValidationDenied)
            val hits = searchProvider(q)
            AppResult.Success(hits.joinToString("\n") { "${it.record.id}@${it.record.version} score=${it.score} ${it.record.title}" })
        },
        situationProposeTasks.id to ToolExecutor { v ->
            val sid = v.args["situationId"] as? String ?: return@ToolExecutor AppResult.Failure(DomainError.ValidationDenied)
            AppResult.Success("proposed tasks for $sid (proposal only, not persisted)")
        },
    )
}
