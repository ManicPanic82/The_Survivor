package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.CapabilitySnapshot
import com.manicpanic82.survivor.domain.KnowledgeRecord
import com.manicpanic82.survivor.domain.Severity
import com.manicpanic82.survivor.domain.Situation
import com.manicpanic82.survivor.domain.TaskState

/** A planner-proposed task (Phase 9 vocabulary PROPOSED; persistence stays repository/UI). */
data class ProposedTask(
    val kind: String,
    val title: String,
    val state: TaskState = TaskState.PROPOSED,
    val provenanceRef: String? = null,
    val essential: Boolean = true,
    val note: String? = null,
)

/**
 * Deterministic pure planner (Stage 3, Phase 9 starter). Rules:
 *  - high-severity record -> first task is escalate/call emergency services;
 *  - always an essential guidance task from the record's steps;
 *  - low battery (<20%) -> ONLY essential tasks (no model/voice/map-refresh tasks), note reason;
 *  - no map pack -> NO route task (manual waypoint/bearing task instead, only if a GPS fix exists).
 */
object SituationPlanner {

    const val KIND_ESCALATE = "ESCALATE"
    const val KIND_GUIDANCE = "GUIDANCE"
    const val KIND_MANUAL_WAYPOINT = "MANUAL_WAYPOINT"
    const val KIND_MODEL_ASSIST = "MODEL_ASSIST"
    const val KIND_MAP_REFRESH = "MAP_REFRESH"
    const val KIND_ROUTE = "ROUTE"

    fun plan(
        situation: Situation?,
        record: KnowledgeRecord?,
        capability: CapabilitySnapshot,
        existing: List<ProposedTask> = emptyList(),
        hasGpsFix: Boolean = false,
        batterySaver: Boolean = false,
    ): List<ProposedTask> {
        val lowBattery = batterySaver || (capability.batteryPercent != null && capability.batteryPercent < 20)
        val tasks = mutableListOf<ProposedTask>()

        if (record != null && (record.severity == Severity.HIGH || record.severity == Severity.CRITICAL)) {
            tasks += ProposedTask(
                kind = KIND_ESCALATE,
                title = "Call emergency services (999 / 112) now — do not delay for guidance",
                provenanceRef = "${record.id}@${record.version}",
                essential = true,
            )
        }

        if (record != null && record.steps.isNotEmpty()) {
            tasks += ProposedTask(
                kind = KIND_GUIDANCE,
                title = "Follow guidance: ${record.title}",
                provenanceRef = "${record.id}@${record.version} (${record.reviewStatus.name})",
                essential = true,
                note = if (lowBattery) "Low battery (<20% or saver): essential task kept, non-essential tasks shed." else null,
            )
        }

        if (!capability.mapsPresent) {
            if (hasGpsFix) {
                tasks += ProposedTask(
                    kind = KIND_MANUAL_WAYPOINT,
                    title = "No map pack: record a manual waypoint / bearing from your GPS fix instead of a route",
                    essential = !lowBattery,
                    note = "No route task: offline map pack not installed.",
                )
            }
        } else if (!lowBattery) {
            tasks += ProposedTask(kind = KIND_ROUTE, title = "Plan route within downloaded map coverage (never guaranteed safe)", essential = false)
        }

        if (!lowBattery) {
            if (capability.modelInstalled && capability.modelLoadable) {
                tasks += ProposedTask(kind = KIND_MODEL_ASSIST, title = "Ask the local AI assistant for help summarising the situation", essential = false)
            }
            if (capability.mapsPresent) {
                tasks += ProposedTask(kind = KIND_MAP_REFRESH, title = "Refresh map view in downloaded region", essential = false)
            }
        }

        val essentialOnly = tasks.filter { it.essential }
        val result = if (lowBattery) essentialOnly.map {
            if (it.note == null) it.copy(note = "Low battery (<20% or saver): non-essential tasks shed.") else it
        } else tasks

        // Existing proposed tasks are preserved (de-duplicated by kind+title), never silently dropped.
        val seen = result.map { "${it.kind}:${it.title}" }.toSet()
        return result + existing.filter { "${it.kind}:${it.title}" !in seen }
    }
}
