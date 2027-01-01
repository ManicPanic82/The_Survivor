package com.manicpanic82.survivor.ui

import com.manicpanic82.survivor.domain.LocationQuality
import com.manicpanic82.survivor.domain.PowerLevel
import com.manicpanic82.survivor.domain.PowerPolicy
import com.manicpanic82.survivor.domain.ProvenanceType
import com.manicpanic82.survivor.domain.ReadinessStatus
import com.manicpanic82.survivor.domain.ReviewStatus
import com.manicpanic82.survivor.domain.SituationState
import com.manicpanic82.survivor.domain.TaskState
import com.manicpanic82.survivor.domain.ThermalStatus
import com.manicpanic82.survivor.domain.WaypointSource
import com.manicpanic82.survivor.domain.communications.NearbyKind
import com.manicpanic82.survivor.domain.navigation.CompassAccuracy
import com.manicpanic82.survivor.domain.preparedness.PreparedKind
import com.manicpanic82.survivor.domain.resources.PackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every label the UI shows for a domain enum must be human copy, never the raw
 * Kotlin `.name` (ACTIVE, SAMPLE_UNREVIEWED, HIGH, ...). Sweeps assert that for
 * every value of every mapped enum, so a newly added enum constant cannot leak.
 */
class UiLabelsTest {

    private fun assertHumanised(rawName: String, label: String) {
        assertTrue("label must not be blank for $rawName", label.isNotBlank())
        assertNotEquals("raw enum name leaked for $rawName", rawName, label)
        assertFalse("label must not contain underscores: $label", label.contains('_'))
        assertEquals("label must be trimmed: [$label]", label.trim(), label)
    }

    @Test
    fun `situation states are humanised`() {
        assertEquals("Active", UiLabels.situationState(SituationState.ACTIVE))
        assertEquals("Paused", UiLabels.situationState(SituationState.PAUSED))
        assertEquals("Closed", UiLabels.situationState(SituationState.CLOSED))
        for (value in SituationState.entries) assertHumanised(value.name, UiLabels.situationState(value))
    }

    @Test
    fun `task states are humanised`() {
        assertEquals("In progress", UiLabels.taskState(TaskState.IN_PROGRESS))
        for (value in TaskState.entries) assertHumanised(value.name, UiLabels.taskState(value))
    }

    @Test
    fun `power banner title names the actual trigger`() {
        assertEquals(
            "Battery saver is on — Conserve: 41%",
            UiLabels.powerBannerTitle(PowerPolicy.evaluate(41, powerSaveMode = true)),
        )
        assertEquals(
            "Low battery — Critical: 15%",
            UiLabels.powerBannerTitle(PowerPolicy.evaluate(15)),
        )
        assertEquals(
            "Low battery — Conserve: 25% · battery saver on",
            UiLabels.powerBannerTitle(PowerPolicy.evaluate(25, powerSaveMode = true)),
        )
        assertEquals(
            "Battery saver is on — Conserve: 100%",
            UiLabels.powerBannerTitle(PowerPolicy.evaluate(100, powerSaveMode = true)),
        )
        assertEquals(
            "Phone is hot — Critical: 100% · battery saver on",
            UiLabels.powerBannerTitle(
                PowerPolicy.evaluate(100, powerSaveMode = true, thermalStatus = ThermalStatus.MODERATE),
            ),
        )
        assertEquals(
            "Battery saver is on — Conserve: level unknown",
            UiLabels.powerBannerTitle(PowerPolicy.evaluate(null, powerSaveMode = true)),
        )
    }

    @Test
    fun `compass accuracy reads as accuracy words`() {
        assertEquals("High accuracy", UiLabels.compassAccuracy(CompassAccuracy.HIGH))
        assertEquals("Uncalibrated", UiLabels.compassAccuracy(CompassAccuracy.UNCALIBRATED))
        for (value in CompassAccuracy.entries) assertHumanised(value.name, UiLabels.compassAccuracy(value))
    }

    @Test
    fun `location quality is never a raw enum`() {
        assertEquals("Good accuracy", UiLabels.locationQuality(LocationQuality.GOOD))
        for (value in LocationQuality.entries) assertHumanised(value.name, UiLabels.locationQuality(value))
    }

    @Test
    fun `waypoint sources are humanised`() {
        assertEquals("GPS fix", UiLabels.waypointSource(WaypointSource.GPS))
        assertEquals("Manual entry", UiLabels.waypointSource(WaypointSource.MANUAL))
        for (value in WaypointSource.entries) assertHumanised(value.name, UiLabels.waypointSource(value))
    }

    @Test
    fun `nearby message kinds are humanised`() {
        assertEquals("Help request", UiLabels.nearbyKind(NearbyKind.HELP_REQUEST))
        for (value in NearbyKind.entries) assertHumanised(value.name, UiLabels.nearbyKind(value))
    }

    @Test
    fun `nearby short labels fit a narrow button and stay distinct`() {
        assertEquals("Help", UiLabels.nearbyKindShort(NearbyKind.HELP_REQUEST))
        for (value in NearbyKind.entries) assertHumanised(value.name, UiLabels.nearbyKindShort(value))
        val short = NearbyKind.entries.map { UiLabels.nearbyKindShort(it) }
        assertEquals(NearbyKind.entries.size, short.toSet().size)
        assertTrue("short labels must stay short: $short", short.all { it.length <= 8 })
    }

    @Test
    fun `power profile and thermal status are humanised`() {
        assertEquals("Conserve", UiLabels.powerLevel(PowerLevel.CONSERVE))
        assertEquals("Moderate", UiLabels.thermalStatus(ThermalStatus.MODERATE))
        for (value in PowerLevel.entries) assertHumanised(value.name, UiLabels.powerLevel(value))
        for (value in ThermalStatus.entries) assertHumanised(value.name, UiLabels.thermalStatus(value))
    }

    @Test
    fun `pack states are humanised`() {
        assertEquals("Active", UiLabels.packState(PackState.ACTIVE))
        assertEquals("Verifying", UiLabels.packState(PackState.VERIFYING))
        for (value in PackState.entries) assertHumanised(value.name, UiLabels.packState(value))
    }

    @Test
    fun `provenance, review status and prepared kinds are humanised`() {
        assertEquals("Deterministic", UiLabels.provenanceType(ProvenanceType.DETERMINISTIC))
        for (value in ProvenanceType.entries) assertHumanised(value.name, UiLabels.provenanceType(value))

        // Honesty wording: SAMPLE must stay visibly unreviewed.
        val sample = UiLabels.reviewStatus(ReviewStatus.SAMPLE_UNREVIEWED)
        assertTrue("SAMPLE must stay labelled: $sample", sample.contains("SAMPLE"))
        assertTrue("unreviewed must stay stated: $sample", sample.contains("unreviewed"))
        for (value in ReviewStatus.entries) assertHumanised(value.name, UiLabels.reviewStatus(value))

        assertEquals("Inventory", UiLabels.preparedKind(PreparedKind.INVENTORY))
        for (value in PreparedKind.entries) assertHumanised(value.name, UiLabels.preparedKind(value))
    }

    @Test
    fun `readiness statuses map to distinct shared status kinds`() {
        assertEquals(StatusKind.READY, StatusLabels.fromReadiness(ReadinessStatus.PASS))
        assertEquals(StatusKind.ATTENTION, StatusLabels.fromReadiness(ReadinessStatus.WARN))
        assertEquals(StatusKind.NOT_READY, StatusLabels.fromReadiness(ReadinessStatus.FAIL))
        assertEquals(StatusKind.UNKNOWN, StatusLabels.fromReadiness(ReadinessStatus.UNKNOWN))
        // Every readiness status maps to a distinct kind: no status is collapsed.
        val mapped = ReadinessStatus.entries.map { StatusLabels.fromReadiness(it) }
        assertEquals(ReadinessStatus.entries.size, mapped.toSet().size)
    }

    @Test
    fun `every status kind has non-blank distinct accessibility text`() {
        val described = StatusKind.entries.map { StatusLabels.contentDescription(it) }
        assertTrue(described.all { it.isNotBlank() })
        assertEquals(StatusKind.entries.size, described.toSet().size)
    }

    @Test
    fun `navigation labels fit a narrow tab and speak the unbroken word`() {
        assertEquals("Everyday", NavigationLabels.spokenLabel(PrimaryTab.HOME))
        assertEquals("Emergency", NavigationLabels.spokenLabel(PrimaryTab.EMERGENCY))
        assertEquals("Field", NavigationLabels.spokenLabel(PrimaryTab.FIELD))
        assertEquals("Disaster", NavigationLabels.spokenLabel(PrimaryTab.DISASTER))

        for (tab in PrimaryTab.entries) {
            assertHumanised(tab.name, NavigationLabels.spokenLabel(tab))
            // Normal scale: one line, exactly the spoken word.
            assertEquals(NavigationLabels.spokenLabel(tab), NavigationLabels.label(tab, twoLines = false))
        }

        // 200% font scale: every word breaks into two balanced, short lines.
        for (tab in PrimaryTab.entries) {
            val lines = NavigationLabels.label(tab, twoLines = true).split('\n')
            assertTrue("two lines expected for $tab", lines.size in 1..2)
            assertTrue("line too wide for a 90dp tab at 2x: $lines", lines.all { it.length <= 6 })
            // Rejoining (dropping the visual hyphen) must give back the spoken word.
            assertEquals(
                NavigationLabels.spokenLabel(tab),
                lines.joinToString("").replace("-", ""),
            )
        }
        assertEquals(true, NavigationLabels.needsTwoLines(2.0f))
        assertEquals(false, NavigationLabels.needsTwoLines(1.0f))
        val spoken = PrimaryTab.entries.map { NavigationLabels.spokenLabel(it) }
        assertEquals("tab names must stay distinct", PrimaryTab.entries.size, spoken.toSet().size)
    }
}
