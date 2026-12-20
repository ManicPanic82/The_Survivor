package com.manicpanic82.survivor.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Room v1 (ADR-0002, plan §4): TEXT UUID PKs app-generated, epoch-millis UTC, enums TEXT, explicit FK onDelete.
// No destructive fallback anywhere.
// Room v2 (Stage 6): adds nearby_messages (durable store-forward queue). Migration(1,2) in SurvivorDatabase.kt
// creates exactly this table; schemas/2.json is the generated source of truth for its CREATE TABLE.

@Entity(tableName = "situations")
data class SituationEntity(
    @PrimaryKey val id: String,
    val state: String,
    val title: String,
    val userSummary: String? = null,
    val riskLevel: String? = null,
    val disasterProfile: String? = null,
    /** v3: encoded emergency-session progress (assessment step + answers) for process-death resume. */
    val progress: String? = null,
    val startedAt: Long,
    val updatedAt: Long,
    val closedAt: Long? = null,
)

@Entity(
    tableName = "situation_tasks",
    foreignKeys = [ForeignKey(entity = SituationEntity::class, parentColumns = ["id"], childColumns = ["situationId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("situationId")],
)
data class SituationTaskEntity(
    @PrimaryKey val id: String,
    val situationId: String,
    val kind: String,
    val state: String,
    val instruction: String,
    val provenanceRef: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(entity = SessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId")],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val body: String,
    val provenanceType: String? = null,
    val knowledgeRefId: String? = null,
    val knowledgePackVersion: String? = null,
    val modelId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "knowledge_packs", primaryKeys = ["packId", "version"])
data class KnowledgePackEntity(
    val packId: String,
    val version: String,
    val state: String,
    val source: String,
    val licence: String,
    val sha256: String?,
    val sizeBytes: Long,
    val region: String?,
    val minAppVersion: String,
    val reviewedAt: Long? = null,
    val expiresAt: Long? = null,
    val installedPath: String? = null,
    val lastValidatedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val failureReason: String? = null,
    val signatureStatus: String? = null,
)

@Entity(
    tableName = "knowledge_entries",
    foreignKeys = [ForeignKey(entity = KnowledgePackEntity::class, parentColumns = ["packId", "version"], childColumns = ["packId", "packVersion"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["packId", "packVersion"])],
)
data class KnowledgeEntryEntity(
    @PrimaryKey val entryId: String,
    val packId: String,
    val packVersion: String,
    val title: String,
    val domain: String,
    val severity: String,
    val region: String,
    val sourceOrg: String,
    val reviewStatus: String,
    val stepsJson: String,
    val warningsJson: String,
    val checksum: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "resource_packs", primaryKeys = ["packId", "version"])
data class ResourcePackEntity(
    val packId: String,
    val version: String,
    val type: String,
    val state: String,
    val coverage: String?,
    val source: String,
    val licence: String,
    val sha256: String?,
    val sizeBytes: Long,
    val minAppVersion: String,
    val dependenciesJson: String,
    val priority: Int = 0,
    val bytesDownloaded: Long = 0,
    val etag: String? = null,
    val stagingPath: String? = null,
    val installedPath: String? = null,
    val lastValidatedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val failureReason: String? = null,
    val signatureStatus: String? = null,
)

@Entity(tableName = "waypoints")
data class WaypointEntity(
    @PrimaryKey val id: String,
    val name: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyM: Float? = null,
    val source: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "location_snapshots")
data class LocationSnapshotEntity(
    @PrimaryKey val id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val bearingDeg: Float? = null,
    val provider: String,
    val quality: String,
    val isMock: Boolean = false,
    val capturedAt: Long,
    val createdAt: Long,
)

@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phoneLabel: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "preparedness_items")
data class PreparednessItemEntity(
    @PrimaryKey val id: String,
    val listKind: String,
    val label: String,
    val quantity: String? = null,
    val expiryDate: String? = null,
    val done: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val operationId: String,
    val idempotencyKey: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val baseVersion: Long,
    val state: String,
    val attempts: Int = 0,
    val nextRetryAt: Long? = null,
    val lastErrorCode: String? = null,
    val isEmergencyData: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "readiness_checks")
data class ReadinessCheckEntity(
    @PrimaryKey val checkKey: String,
    val status: String,
    val detail: String,
    val checkedAt: Long,
)

@Entity(tableName = "app_state")
data class AppStateEntity(
    @PrimaryKey val id: String = "singleton",
    val activeSituationId: String? = null,
    val disasterManualActive: Boolean = false,
    val disasterType: String? = null,
    val disasterSinceText: String? = null,
    val updatedAt: Long,
)

/**
 * Durable nearby store-forward queue (Stage 6, Room v2). Mirrors domain NearbyMessage:
 * kind/state are enum names stored as TEXT, coordinates nullable REAL (present only when
 * the user explicitly included a fix), createdAt/expiresAt/updatedAt epoch-millis UTC.
 * No FK: queued messages outlive any single situation/session by design.
 */
@Entity(tableName = "nearby_messages")
data class NearbyMessagesEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val bodyText: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyM: Float? = null,
    val createdAt: Long,
    val expiresAt: Long,
    val senderLabel: String,
    val state: String,
    val updatedAt: Long,
)
