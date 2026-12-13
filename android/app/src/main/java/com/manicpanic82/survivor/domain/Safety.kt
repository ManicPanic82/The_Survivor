package com.manicpanic82.survivor.domain

/**
 * Context supplied to the safety supervisor for a single decision.
 *
 * @property requiresEscalationFirst True when the situation demands emergency
 *   services contact before any instructional content.
 */
data class SafetyContext(
    val requiresEscalationFirst: Boolean = false
) {
    /** Stage-3 tool-execution context: the supervisor denies any toolId not in the known registry. */
    data class ToolExecution(val toolId: String, val consequential: Boolean = false)
}

/**
 * Outcome of a safety evaluation.
 */
sealed class SafetyDecision {
    /** Content may be shown as-is. */
    object Allow : SafetyDecision()

    /** Show only with explicit SAMPLE/unverified labelling and caveats attached. */
    data class AllowWithSampleLabelling(val reason: String) : SafetyDecision()

    /** High-severity: emergency escalation must be presented before the steps. */
    data class EscalationFirst(val reason: String) : SafetyDecision()

    /** Content must not be shown at all. */
    data class Deny(val reason: String) : SafetyDecision()

    /** User confirmation required before showing. */
    data class RequireConfirmation(val reason: String) : SafetyDecision()

    /** Show with reduced detail / degraded presentation. */
    data class Degrade(val reason: String) : SafetyDecision()
}

/**
 * Pure-Kotlin rule supervisor. No Android imports; fully unit-testable.
 *
 * Stage 1 rules:
 *  - Uncertified (SAMPLE_UNREVIEWED) or STALE records are never presented as
 *    reviewed guidance: they are allowed only with forced SAMPLE labelling.
 *  - CRITICAL/HIGH severity records always force escalation-first presentation:
 *    "call 999/112 first" precedes the steps.
 *  - When the context itself requires escalation first, the decision is
 *    EscalationFirst regardless of severity.
 *  - Reviewed LOW/MODERATE records with no escalation demand are Allowed.
 */
object SafetySupervisor {

    fun evaluate(record: KnowledgeRecord, ctx: SafetyContext = SafetyContext()): SafetyDecision {
        if (ctx.requiresEscalationFirst) {
            return SafetyDecision.EscalationFirst(
                "The situation requires contacting emergency services before following guidance."
            )
        }
        val critical = record.severity == Severity.CRITICAL || record.severity == Severity.HIGH
        val unreviewed = record.reviewStatus != ReviewStatus.REVIEWED

        return when {
            critical && unreviewed -> SafetyDecision.EscalationFirst(
                "High-severity sample guidance: contact emergency services (999/112) first, " +
                    "then follow these steps. This is SAMPLE, unreviewed content."
            )
            critical -> SafetyDecision.EscalationFirst(
                "High-severity guidance: contact emergency services (999/112) first."
            )
            unreviewed -> SafetyDecision.AllowWithSampleLabelling(
                "SAMPLE/unverified content — not expert-reviewed. Treat with caution."
            )
            else -> SafetyDecision.Allow
        }
    }

    /**
     * Stage-3 tool veto: unknown toolIds are Denied (unoverrideable) before any executor runs.
     * Known tools are Allowed here; consequential confirmation is the ToolValidator/pipeline's job.
     */
    fun evaluateTool(ctx: SafetyContext.ToolExecution, knownToolIds: Set<String>): SafetyDecision =
        if (ctx.toolId !in knownToolIds) {
            SafetyDecision.Deny("Unknown tool '${ctx.toolId}' is not in the registry; execution denied.")
        } else {
            SafetyDecision.Allow
        }
}
