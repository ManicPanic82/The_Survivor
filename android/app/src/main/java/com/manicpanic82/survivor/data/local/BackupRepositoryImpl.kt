package com.manicpanic82.survivor.data.local

import androidx.room.withTransaction
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.backup.BackupCodec
import com.manicpanic82.survivor.domain.backup.BackupContact
import com.manicpanic82.survivor.domain.backup.BackupData
import com.manicpanic82.survivor.domain.backup.BackupExportResult
import com.manicpanic82.survivor.domain.backup.BackupFileStore
import com.manicpanic82.survivor.domain.backup.BackupMessage
import com.manicpanic82.survivor.domain.backup.BackupPreparedItem
import com.manicpanic82.survivor.domain.backup.BackupSession
import com.manicpanic82.survivor.domain.backup.BackupSituation
import com.manicpanic82.survivor.domain.backup.BackupTask
import com.manicpanic82.survivor.domain.backup.BackupWaypoint
import com.manicpanic82.survivor.domain.backup.ImportRemapper
import com.manicpanic82.survivor.domain.backup.ImportReport

/**
 * Offline backup export/import (Stage 6). Export reads the Room user tables,
 * encodes via [BackupCodec] and writes filesDir/exports via [BackupFileStore].
 * Import decodes, remaps every id to a fresh UUID (FKs rewritten, orphans
 * dropped+counted by [ImportRemapper]) and INSERTs all rows in one Room
 * transaction. Import never deletes or overwrites existing rows. No cloud.
 */
class BackupRepositoryImpl(
    private val db: SurvivorDatabase,
    private val fileStore: BackupFileStore,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun exportFromDb(nowEpochMs: Long = nowMs()): AppResult<BackupExportResult> = try {
        val data = BackupData(
            exportedAtEpochMs = nowEpochMs,
            situations = db.situationDao().all().map { it.toBackup() },
            sessions = db.messageDao().allSessions().map { it.toBackup() },
            tasks = db.situationTaskDao().all().map { it.toBackup() },
            messages = db.messageDao().allMessages().map { it.toBackup() },
            waypoints = db.waypointDao().all().map { it.toBackup() },
            contacts = db.emergencyContactDao().all().map { it.toBackup() },
            preparedness = db.preparednessDao().all().map { it.toBackup() },
        )
        val file = fileStore.writeNew(BackupCodec.encode(data), nowEpochMs)
        AppResult.Success(
            BackupExportResult(
                filePath = file.absolutePath, fileName = file.name,
                situations = data.situations.size, sessions = data.sessions.size,
                tasks = data.tasks.size, messages = data.messages.size,
                waypoints = data.waypoints.size, contacts = data.contacts.size,
                preparedness = data.preparedness.size,
            )
        )
    } catch (e: Exception) {
        AppResult.Failure(DomainError.CorruptResource)
    }

    suspend fun importFromJson(text: String): AppResult<ImportReport> {
        val decoded = when (val r = BackupCodec.decode(text)) {
            is AppResult.Success -> r.data
            is AppResult.Failure -> return r
        }
        val remapped = ImportRemapper.remap(decoded)
        return try {
            db.withTransaction {
                // Parents first (FK order): sessions, situations, then children.
                for (row in remapped.data.sessions) db.messageDao().ensureSession(row.toEntity())
                for (row in remapped.data.situations) db.situationDao().upsert(row.toEntity())
                for (row in remapped.data.tasks) db.situationTaskDao().upsert(row.toEntity())
                for (row in remapped.data.messages) db.messageDao().upsert(row.toEntity())
                for (row in remapped.data.waypoints) db.waypointDao().upsert(row.toEntity())
                for (row in remapped.data.contacts) db.emergencyContactDao().upsert(row.toEntity())
                for (row in remapped.data.preparedness) db.preparednessDao().upsert(row.toEntity())
            }
            AppResult.Success(remapped.report)
        } catch (e: Exception) {
            AppResult.Failure(DomainError.CorruptResource)
        }
    }

    private fun SituationEntity.toBackup() = BackupSituation(
        id = id, state = state, title = title, userSummary = userSummary, riskLevel = riskLevel,
        disasterProfile = disasterProfile, startedAt = startedAt, updatedAt = updatedAt,
        closedAt = closedAt, progress = progress,
    )
    private fun BackupSituation.toEntity() = SituationEntity(
        id = id, state = state, title = title, userSummary = userSummary, riskLevel = riskLevel,
        disasterProfile = disasterProfile, startedAt = startedAt, updatedAt = updatedAt,
        closedAt = closedAt, progress = progress,
    )
    private fun SessionEntity.toBackup() = BackupSession(id, createdAt, updatedAt)
    private fun BackupSession.toEntity() = SessionEntity(id, createdAt, updatedAt)
    private fun SituationTaskEntity.toBackup() = BackupTask(
        id, situationId, kind, state, instruction, provenanceRef, createdAt, updatedAt,
    )
    private fun BackupTask.toEntity() = SituationTaskEntity(
        id, situationId, kind, state, instruction, provenanceRef, createdAt, updatedAt,
    )
    private fun MessageEntity.toBackup() = BackupMessage(
        id, sessionId, role, body, provenanceType, knowledgeRefId, knowledgePackVersion, modelId, createdAt, updatedAt,
    )
    private fun BackupMessage.toEntity() = MessageEntity(
        id, sessionId, role, body, provenanceType, knowledgeRefId, knowledgePackVersion, modelId, createdAt, updatedAt,
    )
    private fun WaypointEntity.toBackup() = BackupWaypoint(
        id, name, latitude, longitude, accuracyM, source, note, createdAt, updatedAt,
    )
    private fun BackupWaypoint.toEntity() = WaypointEntity(
        id, name, latitude, longitude, accuracyM, source, note, createdAt, updatedAt,
    )
    private fun EmergencyContactEntity.toBackup() = BackupContact(id, name, phoneLabel, note, createdAt, updatedAt)
    private fun BackupContact.toEntity() = EmergencyContactEntity(id, name, phoneLabel, note, createdAt, updatedAt)
    private fun PreparednessItemEntity.toBackup() = BackupPreparedItem(
        id, listKind, label, quantity, expiryDate, done, createdAt, updatedAt,
    )
    private fun BackupPreparedItem.toEntity() = PreparednessItemEntity(
        id, listKind, label, quantity, expiryDate, done, createdAt, updatedAt,
    )
}
