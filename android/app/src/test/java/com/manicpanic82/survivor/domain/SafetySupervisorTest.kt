package com.manicpanic82.survivor.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class SafetySupervisorTest {

    private fun record(
        severity: Severity = Severity.MODERATE,
        reviewStatus: ReviewStatus = ReviewStatus.REVIEWED
    ) = KnowledgeRecord(
        id = "test-record",
        version = "1",
        title = "Test",
        domain = "test",
        severity = severity,
        sourceOrg = "Test Org",
        reviewStatus = reviewStatus,
        steps = listOf("Step one"),
        warnings = emptyList(),
        contraindications = emptyList()
    )

    @Test
    fun `critical sample forces escalation-first and sample labelling`() {
        val decision = SafetySupervisor.evaluate(
            record(severity = Severity.CRITICAL, reviewStatus = ReviewStatus.SAMPLE_UNREVIEWED)
        )
        assertTrue(decision is SafetyDecision.EscalationFirst)
        val reason = (decision as SafetyDecision.EscalationFirst).reason
        assertTrue(reason.contains("999"))
        assertTrue(reason.contains("SAMPLE"))
    }

    @Test
    fun `high severity reviewed still forces escalation-first`() {
        val decision = SafetySupervisor.evaluate(
            record(severity = Severity.HIGH, reviewStatus = ReviewStatus.REVIEWED)
        )
        assertTrue(decision is SafetyDecision.EscalationFirst)
    }

    @Test
    fun `unreviewed low severity is allowed only with sample labelling`() {
        val decision = SafetySupervisor.evaluate(
            record(severity = Severity.LOW, reviewStatus = ReviewStatus.SAMPLE_UNREVIEWED)
        )
        assertTrue(decision is SafetyDecision.AllowWithSampleLabelling)
    }

    @Test
    fun `reviewed moderate record is allowed`() {
        val decision = SafetySupervisor.evaluate(
            record(severity = Severity.MODERATE, reviewStatus = ReviewStatus.REVIEWED)
        )
        assertTrue(decision === SafetyDecision.Allow)
    }

    @Test
    fun `context escalation-first overrides reviewed low severity`() {
        val decision = SafetySupervisor.evaluate(
            record(severity = Severity.LOW, reviewStatus = ReviewStatus.REVIEWED),
            SafetyContext(requiresEscalationFirst = true)
        )
        assertTrue(decision is SafetyDecision.EscalationFirst)
    }
}
