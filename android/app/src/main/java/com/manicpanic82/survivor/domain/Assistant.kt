package com.manicpanic82.survivor.domain

/**
 * A deterministic (no-model) assistant reply.
 *
 * @property message Body text composed strictly from retrieved record steps.
 * @property provenance Refs in the form "recordId@version (sourceOrg, reviewStatus)".
 * @property isSample True when any contributing record is SAMPLE_UNREVIEWED.
 * @property hasNoModel True always in Stage 1 — no AI model is installed.
 */
data class AssistantReply(
    val message: String,
    val provenance: List<String>,
    val isSample: Boolean,
    val hasNoModel: Boolean = true
)

/**
 * Deterministic assistant: composes answers strictly from retrieved knowledge
 * steps plus provenance refs. Never invents content. Labelled
 * "Offline guidance — no AI model" whenever there is no model.
 */
object DeterministicAssistant {

    const val NO_MODEL_LABEL = "Offline guidance — no AI model"
    const val SAMPLE_LABEL = "SAMPLE — unreviewed guidance, not expert-verified"

    /**
     * Builds a reply for [query] from [hits].
     *
     * - Empty hits -> [AppResult.Failure] with [DomainError.NoModelAvailable]? No:
     *   the assistant must still answer honestly. We return a Success reply whose
     *   message explains no matching local guidance was found, directs the user to
     *   emergency services for urgent matters, and carries the no-model label.
     *   (Unit tests assert this safe-fallback behaviour.)
     */
    fun answer(query: String, hits: List<KnowledgeHit>): AssistantReply {
        if (hits.isEmpty()) {
            return AssistantReply(
                message = "I could not find matching local guidance for \"$query\". " +
                    "If this is an emergency, call 999 / 112 now. " +
                    "Otherwise, try different words, or use the Emergency screen for step-by-step guidance.",
                provenance = emptyList(),
                isSample = false
            )
        }

        val body = StringBuilder()
        body.appendLine("$NO_MODEL_LABEL")
        val anySample = hits.any { it.isSample }
        if (anySample) {
            body.appendLine(SAMPLE_LABEL)
            body.appendLine()
        }
        body.appendLine("Based on stored local guidance for \"$query\":")
        body.appendLine()
        for (hit in hits.take(2)) {
            body.appendLine("• ${hit.record.title} (${hit.record.sourceOrg}, ${hit.record.reviewStatus.name})")
            hit.record.steps.forEachIndexed { index, step ->
                body.appendLine("  ${index + 1}. $step")
            }
            if (hit.record.warnings.isNotEmpty()) {
                body.appendLine("  Warnings:")
                hit.record.warnings.forEach { body.appendLine("  - $it") }
            }
            body.appendLine()
        }
        body.appendLine("If someone is in immediate danger, call 999 / 112 first — do not delay for guidance.")

        val provenance = hits.map { hit ->
            val r = hit.record
            "${r.id}@${r.version} (${r.sourceOrg}, ${r.reviewStatus.name})"
        }
        return AssistantReply(
            message = body.toString().trim(),
            provenance = provenance,
            isSample = anySample
        )
    }

    /**
     * Explicit no-model failure path: when the caller requires a model-backed
     * response and none is available, this returns [DomainError.NoModelAvailable]
     * so the UI can switch to deterministic guidance instead of pretending.
     */
    fun requireModel(): AppResult<String> = AppResult.Failure(DomainError.NoModelAvailable)
}
