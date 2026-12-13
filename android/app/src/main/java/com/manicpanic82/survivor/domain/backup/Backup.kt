package com.manicpanic82.survivor.domain.backup

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Offline backup DTOs (Phase 2/13, Stage 6). Mirror the Room user tables 1:1
 * (FK ids as strings, enum names as TEXT) so export/import is a faithful copy.
 *
 * INCLUDED: situations, sessions, situation_tasks, messages, waypoints,
 * emergency_contacts, preparedness_items.
 * EXCLUDED by construction (never serialised here):
 *  - location_snapshots: precise location history (privacy; ephemeral fixes)
 *  - knowledge/resource packs and model files: re-downloadable, licence-bound
 *  - readiness_checks: derived state, recomputed by the self-test
 *  - sync_queue: operational queue, not user records
 *  - nearby_messages: transient expiring queue (24h), not user records
 *  - app_state: runtime pointer; active situation is recovered from situations.state
 *  - photos on disk: files, not database rows (export them via the OS if needed)
 * A backup file is sensitive: it contains situations, messages, contacts and
 * waypoint coordinates in plain JSON. Store/share it only as the user directs.
 */
@Serializable
data class BackupData(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val exportedAtEpochMs: Long,
    val situations: List<BackupSituation> = emptyList(),
    val sessions: List<BackupSession> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val messages: List<BackupMessage> = emptyList(),
    val waypoints: List<BackupWaypoint> = emptyList(),
    val contacts: List<BackupContact> = emptyList(),
    val preparedness: List<BackupPreparedItem> = emptyList(),
) {
    companion object { const val CURRENT_FORMAT_VERSION = 1 }
}

@Serializable
data class BackupSituation(
    val id: String, val state: String, val title: String,
    val userSummary: String? = null, val riskLevel: String? = null, val disasterProfile: String? = null,
    val startedAt: Long, val updatedAt: Long, val closedAt: Long? = null,
    /** Room v3 emergency-session progress (encoded step/answers); optional for older backups. */
    val progress: String? = null,
)

@Serializable
data class BackupSession(val id: String, val createdAt: Long, val updatedAt: Long)

@Serializable
data class BackupTask(
    val id: String, val situationId: String, val kind: String, val state: String,
    val instruction: String, val provenanceRef: String? = null,
    val createdAt: Long, val updatedAt: Long,
)

@Serializable
data class BackupMessage(
    val id: String, val sessionId: String, val role: String, val body: String,
    val provenanceType: String? = null, val knowledgeRefId: String? = null,
    val knowledgePackVersion: String? = null, val modelId: String? = null,
    val createdAt: Long, val updatedAt: Long,
)

@Serializable
data class BackupWaypoint(
    val id: String, val name: String,
    val latitude: Double? = null, val longitude: Double? = null, val accuracyM: Float? = null,
    val source: String, val note: String? = null,
    val createdAt: Long, val updatedAt: Long,
)

@Serializable
data class BackupContact(
    val id: String, val name: String, val phoneLabel: String? = null, val note: String? = null,
    val createdAt: Long, val updatedAt: Long,
)

@Serializable
data class BackupPreparedItem(
    val id: String, val listKind: String, val label: String,
    val quantity: String? = null, val expiryDate: String? = null, val done: Boolean = false,
    val createdAt: Long, val updatedAt: Long,
)

/** Counts of an import (inserted rows per table) plus rows dropped as orphans/duplicates. */
data class ImportReport(
    val situations: Int = 0, val sessions: Int = 0, val tasks: Int = 0, val messages: Int = 0,
    val waypoints: Int = 0, val contacts: Int = 0, val preparedness: Int = 0,
    val droppedTasks: Int = 0, val droppedMessages: Int = 0, val droppedDuplicates: Int = 0,
) {
    val totalImported: Int get() = situations + sessions + tasks + messages + waypoints + contacts + preparedness
    val totalDropped: Int get() = droppedTasks + droppedMessages + droppedDuplicates
    fun summary(): String =
        "situations=$situations, sessions=$sessions, tasks=$tasks, messages=$messages, " +
            "waypoints=$waypoints, contacts=$contacts, preparedness=$preparedness; dropped=$totalDropped"
}

/** Result of writing a backup file (path is on-device; UI shows it verbatim). */
data class BackupExportResult(
    val filePath: String, val fileName: String,
    val situations: Int, val sessions: Int, val tasks: Int, val messages: Int,
    val waypoints: Int, val contacts: Int, val preparedness: Int,
) {
    fun countsText(): String =
        "situations=$situations, sessions=$sessions, tasks=$tasks, messages=$messages, " +
            "waypoints=$waypoints, contacts=$contacts, preparedness=$preparedness"
}

/** Result of [ImportRemapper.remap]: rewritten data plus what was imported/dropped. */
data class RemappedBackup(val data: BackupData, val report: ImportReport)

/**
 * Compact JSON codec for [BackupData]. encode() never fails for a well-formed DTO.
 * decode() validates formatVersion == 1 and returns a typed ValidationDenied
 * failure for unsupported versions and for malformed JSON (never throws).
 */
object BackupCodec {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true // tolerate additive fields within format v1
    }

    fun encode(data: BackupData): String = json.encodeToString(BackupData.serializer(), data)

    fun decode(text: String): AppResult<BackupData> = try {
        val decoded = json.decodeFromString(BackupData.serializer(), text)
        if (decoded.formatVersion != BackupData.CURRENT_FORMAT_VERSION) {
            AppResult.Failure(DomainError.ValidationDenied)
        } else {
            AppResult.Success(decoded)
        }
    } catch (e: Exception) {
        AppResult.Failure(DomainError.ValidationDenied)
    }
}

/**
 * Pure import remapping: every imported row gets a NEW id (UUID.randomUUID by
 * default; injectable for deterministic tests), FKs are rewritten through the
 * old->new maps, and rows whose FK parent is absent from the backup are dropped
 * and counted. Nothing is overwritten and nothing existing is deleted: import
 * only ever INSERTs new rows. Row order is preserved within each list.
 *
 * FK reality of Room v1: tasks reference situations; messages reference
 * sessions; sessions reference nothing (no situationId column), so messages
 * have no situation FK to rewrite.
 */
object ImportRemapper {
    fun remap(
        input: BackupData,
        newId: () -> String = { UUID.randomUUID().toString() },
    ): RemappedBackup {
        var droppedDuplicates = 0

        val situationIds = LinkedHashMap<String, String>()
        val situations = ArrayList<BackupSituation>(input.situations.size)
        for (row in input.situations) {
            if (situationIds.containsKey(row.id)) { droppedDuplicates++; continue }
            val fresh = newId()
            situationIds[row.id] = fresh
            situations += row.copy(id = fresh)
        }

        val sessionIds = LinkedHashMap<String, String>()
        val sessions = ArrayList<BackupSession>(input.sessions.size)
        for (row in input.sessions) {
            if (sessionIds.containsKey(row.id)) { droppedDuplicates++; continue }
            val fresh = newId()
            sessionIds[row.id] = fresh
            sessions += row.copy(id = fresh)
        }

        var droppedTasks = 0
        val tasks = ArrayList<BackupTask>()
        for (row in input.tasks) {
            val parent = situationIds[row.situationId]
            if (parent == null) { droppedTasks++; continue }
            tasks += row.copy(id = newId(), situationId = parent)
        }

        var droppedMessages = 0
        val messages = ArrayList<BackupMessage>()
        for (row in input.messages) {
            val parent = sessionIds[row.sessionId]
            if (parent == null) { droppedMessages++; continue }
            messages += row.copy(id = newId(), sessionId = parent)
        }

        fun <T> remapStandalone(rows: List<T>, copyWithId: (T, String) -> T): List<T> =
            rows.map { copyWithId(it, newId()) }

        val waypoints = remapStandalone(input.waypoints) { r, id -> r.copy(id = id) }
        val contacts = remapStandalone(input.contacts) { r, id -> r.copy(id = id) }
        val preparedness = remapStandalone(input.preparedness) { r, id -> r.copy(id = id) }

        val report = ImportReport(
            situations = situations.size, sessions = sessions.size, tasks = tasks.size,
            messages = messages.size, waypoints = waypoints.size, contacts = contacts.size,
            preparedness = preparedness.size,
            droppedTasks = droppedTasks, droppedMessages = droppedMessages,
            droppedDuplicates = droppedDuplicates,
        )
        val data = input.copy(
            situations = situations, sessions = sessions, tasks = tasks, messages = messages,
            waypoints = waypoints, contacts = contacts, preparedness = preparedness,
        )
        return RemappedBackup(data, report)
    }
}
