package com.manicpanic82.survivor.ui

import com.manicpanic82.survivor.domain.LocationQuality
import com.manicpanic82.survivor.domain.PowerLevel
import com.manicpanic82.survivor.domain.PowerPolicy
import com.manicpanic82.survivor.domain.PowerSnapshot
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

/**
 * Human labels for domain values that reach the UI.
 *
 * Raw enum `.name` values (ACTIVE, SAMPLE_UNREVIEWED, HIGH, ...) are never shown to
 * users directly: each is mapped here to exact, stable copy. Pure and UI-free so the
 * mappings are JVM unit-tested. Technical identifiers that genuinely are technical
 * (record id@version, epoch timestamps, provider names, file names) stay as they are.
 */
internal object UiLabels {

    fun situationState(value: SituationState): String = when (value) {
        SituationState.ACTIVE -> "Active"
        SituationState.PAUSED -> "Paused"
        SituationState.CLOSED -> "Closed"
    }

    fun taskState(value: TaskState): String = when (value) {
        TaskState.PROPOSED -> "Proposed"
        TaskState.IN_PROGRESS -> "In progress"
        TaskState.COMPLETED -> "Completed"
        TaskState.FAILED -> "Failed"
        TaskState.UNVERIFIED -> "Unverified"
    }

    fun compassAccuracy(value: CompassAccuracy): String = when (value) {
        CompassAccuracy.HIGH -> "High accuracy"
        CompassAccuracy.MEDIUM -> "Medium accuracy"
        CompassAccuracy.LOW -> "Low accuracy"
        CompassAccuracy.UNCALIBRATED -> "Uncalibrated"
        CompassAccuracy.UNAVAILABLE -> "Unavailable"
    }

    fun locationQuality(value: LocationQuality): String = when (value) {
        LocationQuality.GOOD -> "Good accuracy"
        LocationQuality.DEGRADED -> "Degraded accuracy"
        LocationQuality.POOR -> "Poor accuracy"
    }

    fun waypointSource(value: WaypointSource): String = when (value) {
        WaypointSource.GPS -> "GPS fix"
        WaypointSource.MANUAL -> "Manual entry"
        WaypointSource.IMPORT -> "Imported"
    }

    fun nearbyKind(value: NearbyKind): String = when (value) {
        NearbyKind.HELP_REQUEST -> "Help request"
        NearbyKind.STATUS -> "Status"
        NearbyKind.LOCATION_SHARE -> "Location share"
        NearbyKind.MEETING_POINT -> "Meeting point"
    }

    /**
     * Short label for the 2x2 message-type grid. Only the grid uses these:
     * the queued message cards keep the full [nearbyKind] wording.
     */
    fun nearbyKindShort(value: NearbyKind): String = when (value) {
        NearbyKind.HELP_REQUEST -> "Help"
        NearbyKind.STATUS -> "Status"
        NearbyKind.LOCATION_SHARE -> "Location"
        NearbyKind.MEETING_POINT -> "Meet"
    }

    fun powerLevel(value: PowerLevel): String = when (value) {
        PowerLevel.NORMAL -> "Normal"
        PowerLevel.CONSERVE -> "Conserve"
        PowerLevel.CRITICAL -> "Critical"
    }

    /**
     * Headline for the Home power banner, named after the actual trigger so a
     * thermal+saver CRITICAL state at high battery never reads "Low battery".
     */
    fun powerBannerTitle(snapshot: PowerSnapshot): String {
        val level = snapshot.levelPercent?.let { "$it%" } ?: "level unknown"
        val profile = powerLevel(snapshot.profile)
        val lowBattery = snapshot.levelPercent != null &&
            snapshot.levelPercent < PowerPolicy.CONSERVE_THRESHOLD_PERCENT
        return when {
            lowBattery -> "Low battery — $profile: $level" +
                if (snapshot.powerSaveMode) " · battery saver on" else ""
            snapshot.powerSaveMode && PowerPolicy.isThermalHot(snapshot.thermalStatus) ->
                "Phone is hot — $profile: $level · battery saver on"
            snapshot.powerSaveMode -> "Battery saver is on — $profile: $level"
            else -> "Power saving — $profile: $level"
        }
    }

    fun thermalStatus(value: ThermalStatus): String = when (value) {
        ThermalStatus.UNKNOWN -> "Unknown"
        ThermalStatus.NONE -> "Normal"
        ThermalStatus.LIGHT -> "Light"
        ThermalStatus.MODERATE -> "Moderate"
        ThermalStatus.SEVERE -> "Severe"
        ThermalStatus.CRITICAL -> "Critical"
        ThermalStatus.EMERGENCY -> "Emergency"
    }

    fun packState(value: PackState): String = when (value) {
        PackState.DOWNLOADING -> "Downloading"
        PackState.VERIFYING -> "Verifying"
        PackState.INSTALLED -> "Installed"
        PackState.ACTIVE -> "Active"
        PackState.SUPERSEDED -> "Superseded"
        PackState.CORRUPT -> "Corrupt"
        PackState.INCOMPATIBLE -> "Incompatible"
        PackState.STAGED -> "Staged"
    }

    fun provenanceType(value: ProvenanceType): String = when (value) {
        ProvenanceType.DETERMINISTIC -> "Deterministic"
        ProvenanceType.RETRIEVED -> "Retrieved"
        ProvenanceType.MODEL -> "Model"
    }

    /** Honesty wording is preserved: SAMPLE is always named as unreviewed. */
    fun reviewStatus(value: ReviewStatus): String = when (value) {
        ReviewStatus.REVIEWED -> "Reviewed"
        ReviewStatus.SAMPLE_UNREVIEWED -> "SAMPLE — unreviewed"
        ReviewStatus.STALE -> "Stale"
    }

    fun preparedKind(value: PreparedKind): String = when (value) {
        PreparedKind.PLAN -> "Plan"
        PreparedKind.CHECKLIST -> "Checklist"
        PreparedKind.INVENTORY -> "Inventory"
    }
}

/**
 * Semantic status shown by the shared StatusRow. The icon shape and the visible text
 * both carry the meaning; colour is only ever reinforcement (never the only carrier).
 */
internal enum class StatusKind { READY, ATTENTION, NOT_READY, UNKNOWN, INFO }

/** Pure mapping between domain readiness results and [StatusKind], plus accessibility copy. */
internal object StatusLabels {

    fun fromReadiness(status: ReadinessStatus): StatusKind = when (status) {
        ReadinessStatus.PASS -> StatusKind.READY
        ReadinessStatus.WARN -> StatusKind.ATTENTION
        ReadinessStatus.FAIL -> StatusKind.NOT_READY
        ReadinessStatus.UNKNOWN -> StatusKind.UNKNOWN
    }

    /** Spoken/accessible status word for the row icon (never colour-only). */
    fun contentDescription(kind: StatusKind): String = when (kind) {
        StatusKind.READY -> "Ready"
        StatusKind.ATTENTION -> "Needs attention"
        StatusKind.NOT_READY -> "Not ready"
        StatusKind.UNKNOWN -> "Not checked"
        StatusKind.INFO -> "Information"
    }
}

/**
 * Primary bottom-navigation tabs. Kept separate from the Compose [Destination]
 * enum so the label rules are pure and JVM-testable.
 */
internal enum class PrimaryTab { HOME, EMERGENCY, FIELD, DISASTER }

/**
 * Bottom-navigation labels that stay readable at 200% font scale on a 360dp screen.
 *
 * One 90dp tab cannot hold "Emergency" at 200% font scale, so the visible label
 * switches to two balanced lines ("Emer-" / "gency") instead of stranding a single
 * letter ("Emergenc" / "y"). The break is explicit rather than left to platform
 * hyphenation: Android 13 on the test emulator ignored both soft hyphens and
 * [androidx.compose.ui.text.style.LineBreak.Paragraph] hyphenation (evidence
 * 2026-12-22). TalkBack always gets the unbroken word via [spokenLabel].
 */
internal object NavigationLabels {

    /** Font scale at which a 90dp tab can no longer hold the longest tab name. */
    const val TWO_LINE_FONT_SCALE = 1.5f

    fun needsTwoLines(fontScale: Float): Boolean = fontScale >= TWO_LINE_FONT_SCALE

    /** Full, unbroken tab name: the accessible name at any scale. */
    fun spokenLabel(tab: PrimaryTab): String = when (tab) {
        PrimaryTab.HOME -> "Everyday"
        PrimaryTab.EMERGENCY -> "Emergency"
        PrimaryTab.FIELD -> "Field"
        PrimaryTab.DISASTER -> "Disaster"
    }

    /**
     * Visible label. At normal scale it is the whole word on one line; when the
     * user's font scale needs it, the word is split into two balanced lines with a
     * trailing hyphen on the first. [spokenLabel] stays the source of truth.
     */
    fun label(tab: PrimaryTab, twoLines: Boolean): String = when {
        !twoLines -> spokenLabel(tab)
        tab == PrimaryTab.HOME -> "Every-\nday"
        tab == PrimaryTab.EMERGENCY -> "Emer-\ngency"
        tab == PrimaryTab.DISASTER -> "Disas-\nter"
        else -> spokenLabel(tab)
    }
}
