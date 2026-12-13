package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.CapabilitySnapshot
import com.manicpanic82.survivor.domain.KnowledgeRecord
import com.manicpanic82.survivor.domain.ReviewStatus
import com.manicpanic82.survivor.domain.Severity
import com.manicpanic82.survivor.domain.Situation
import com.manicpanic82.survivor.domain.SituationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerTest {

    private fun record(severity: Severity = Severity.MODERATE) = KnowledgeRecord(
        id = "rec-1", version = "0.1.0", title = "Test guidance", domain = "test",
        severity = severity, sourceOrg = "SAMPLE", reviewStatus = ReviewStatus.SAMPLE_UNREVIEWED,
        steps = listOf("Step one", "Step two"), warnings = emptyList(), contraindications = emptyList(),
    )

    private fun situation() = Situation(id = "s1", state = SituationState.ACTIVE, createdAt = 1L, title = "Lost")

    @Test fun `essential guidance task always comes from the record`() {
        val tasks = SituationPlanner.plan(situation(), record(), CapabilitySnapshot(batteryPercent = 80))
        assertTrue(tasks.any { it.kind == SituationPlanner.KIND_GUIDANCE && it.essential })
        assertTrue(tasks.first { it.kind == SituationPlanner.KIND_GUIDANCE }.provenanceRef!!.contains("rec-1@0.1.0"))
    }

    @Test fun `low battery sheds non-essential model and map tasks`() {
        val cap = CapabilitySnapshot(modelInstalled = true, modelLoadable = true, mapsPresent = true, batteryPercent = 10)
        val tasks = SituationPlanner.plan(situation(), record(), cap, hasGpsFix = true)
        assertTrue("only essential tasks under low battery: $tasks", tasks.all { it.essential })
        assertTrue(tasks.none { it.kind == SituationPlanner.KIND_MODEL_ASSIST })
        assertTrue(tasks.none { it.kind == SituationPlanner.KIND_MAP_REFRESH })
        assertTrue(tasks.none { it.kind == SituationPlanner.KIND_ROUTE })
        assertTrue(tasks.any { it.note?.contains("Low battery") == true })
    }

    @Test fun `battery saver also sheds non-essential tasks`() {
        val cap = CapabilitySnapshot(modelInstalled = true, modelLoadable = true, batteryPercent = 90)
        val tasks = SituationPlanner.plan(situation(), record(), cap, batterySaver = true)
        assertTrue(tasks.all { it.essential })
    }

    @Test fun `no map pack means no route task and manual waypoint only with a fix`() {
        val cap = CapabilitySnapshot(mapsPresent = false, batteryPercent = 90)
        val noFix = SituationPlanner.plan(situation(), record(), cap, hasGpsFix = false)
        assertTrue(noFix.none { it.kind == SituationPlanner.KIND_ROUTE })
        assertTrue(noFix.none { it.kind == SituationPlanner.KIND_MANUAL_WAYPOINT })

        val withFix = SituationPlanner.plan(situation(), record(), cap, hasGpsFix = true)
        assertTrue(withFix.none { it.kind == SituationPlanner.KIND_ROUTE })
        assertTrue(withFix.any { it.kind == SituationPlanner.KIND_MANUAL_WAYPOINT })
    }

    @Test fun `high severity record puts escalation task first`() {
        val tasks = SituationPlanner.plan(
            situation(), record(Severity.CRITICAL),
            CapabilitySnapshot(batteryPercent = 90, mapsPresent = true),
        )
        assertEquals(SituationPlanner.KIND_ESCALATE, tasks.first().kind)
        assertTrue(tasks.first().title.contains("999"))
    }

    @Test fun `existing proposed tasks are preserved`() {
        val existing = listOf(ProposedTask(kind = "CHECK", title = "Check torch batteries"))
        val tasks = SituationPlanner.plan(situation(), record(), CapabilitySnapshot(batteryPercent = 90), existing = existing)
        assertTrue(tasks.contains(existing.single()))
    }

    @Test fun `no record still yields no invented guidance task`() {
        val tasks = SituationPlanner.plan(situation(), null, CapabilitySnapshot(batteryPercent = 90))
        assertTrue(tasks.none { it.kind == SituationPlanner.KIND_GUIDANCE })
        assertTrue(tasks.none { it.kind == SituationPlanner.KIND_ESCALATE })
    }
}
