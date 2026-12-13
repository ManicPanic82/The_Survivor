package com.manicpanic82.survivor.domain

import com.manicpanic82.survivor.domain.resources.PackInstallRecord
import com.manicpanic82.survivor.domain.resources.SyncItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Checkpoint appended on situation creation/answer/stepper advance (persisted; restores after death). */
data class SituationCheckpoint(
    val situationId: String,
    val note: String,
    val at: Long,
    val stepIndex: Int? = null,
)

interface SituationRepositoryPort {
    val active: Flow<Situation?>
    suspend fun activeOrNull(): AppResult<Situation?>
    /** Create-or-restore: returns existing ACTIVE (via SituationRules) or creates new. */
    suspend fun createOrRestore(title: String, now: Long = System.currentTimeMillis()): AppResult<Situation>
    suspend fun save(situation: Situation, checkpoint: SituationCheckpoint? = null): AppResult<Unit>
    suspend fun appendCheckpoint(checkpoint: SituationCheckpoint): AppResult<Unit>
    suspend fun transition(id: String, next: SituationState): AppResult<Unit>
    suspend fun transitionTask(situationId: String, taskId: String, next: TaskState): AppResult<Unit>
    suspend fun tasks(situationId: String): List<SituationTask>
}

enum class MessageRole { USER, ASSISTANT, SYSTEM_NOTICE }
enum class ProvenanceType { DETERMINISTIC, RETRIEVED, MODEL }

data class StoredMessage(
    val id: String,
    val sessionId: String,
    val role: MessageRole,
    val body: String,
    val createdAt: Long,
    val provenanceType: ProvenanceType? = null,
    val knowledgeRefId: String? = null,
    val knowledgePackVersion: String? = null,
    val modelId: String? = null,
)

interface MessageRepositoryPort {
    fun messages(sessionId: String): Flow<List<StoredMessage>>
    suspend fun append(message: StoredMessage): AppResult<Unit>
}

enum class WaypointSource { GPS, MANUAL, IMPORT }

data class StoredWaypoint(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyM: Float? = null,
    val source: WaypointSource = WaypointSource.MANUAL,
    val note: String? = null,
)

interface WaypointRepositoryPort {
    val waypoints: Flow<List<StoredWaypoint>>
    suspend fun add(waypoint: StoredWaypoint): AppResult<Unit>
    suspend fun all(): List<StoredWaypoint>
}

data class LocationSnapshotRecord(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val bearingDeg: Float?,
    val provider: String,
    val capturedAt: Long,
    val quality: LocationQuality,
    val isMock: Boolean = false,
)

interface LocationSnapshotRepositoryPort {
    suspend fun save(snapshot: LocationSnapshotRecord): AppResult<Unit>
    suspend fun latest(): LocationSnapshotRecord?
}

enum class ReadinessCheckStatus { PASS, WARN, FAIL, UNKNOWN }

data class StoredReadinessCheck(
    val checkKey: String,
    val status: ReadinessCheckStatus,
    val detail: String,
    val checkedAt: Long,
)

interface ReadinessRepositoryPort {
    fun checks(): Flow<List<StoredReadinessCheck>>
    suspend fun saveAll(checks: List<StoredReadinessCheck>): AppResult<Unit>
    suspend fun lastRunAt(): Long?
}

/** Disaster manual profile persisted in DataStore settings. Never auto-set. */
data class DisasterProfileSettings(
    val active: Boolean = false,
    val type: String? = null,
    val sinceText: String? = null,
    val sinceEpochMs: Long? = null,
)

data class AppSettings(
    val themeDark: Boolean? = null, // null = follow system
    val disaster: DisasterProfileSettings = DisasterProfileSettings(),
    val allowMeteredDownloads: Boolean = false,
    val storageBudgetMb: Int = DEFAULT_STORAGE_BUDGET_MB,
    val onboardingSeen: Boolean = false,
) {
    companion object { const val DEFAULT_STORAGE_BUDGET_MB = 2048 }
}

/** Pure mapper extracted for unit tests (Preferences map is represented as raw values upstream). */
object SettingsMapping {
    fun disaster(active: Boolean?, type: String?, sinceText: String?, themeDark: Boolean?): DisasterProfileSettings =
        DisasterProfileSettings(active = active == true, type = type?.takeIf { it.isNotBlank() },
            sinceText = sinceText?.takeIf { it.isNotBlank() }, sinceEpochMs = null)

    fun settings(
        themeDark: Boolean?, disasterActive: Boolean?, disasterType: String?, disasterSince: String?,
        disasterSinceEpochMs: Long?, allowMetered: Boolean?, storageBudgetMb: Int?, onboardingSeen: Boolean?,
    ): AppSettings = AppSettings(
        themeDark = themeDark,
        disaster = DisasterProfileSettings(
            active = disasterActive == true,
            type = disasterType?.takeIf { it.isNotBlank() },
            sinceText = disasterSince?.takeIf { it.isNotBlank() },
            sinceEpochMs = disasterSinceEpochMs,
        ),
        allowMeteredDownloads = allowMetered == true,
        storageBudgetMb = storageBudgetMb?.takeIf { it > 0 } ?: AppSettings.DEFAULT_STORAGE_BUDGET_MB,
        onboardingSeen = onboardingSeen == true,
    )
}

interface SettingsRepositoryPort {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings): AppResult<Unit>
    suspend fun setDisaster(profile: DisasterProfileSettings): AppResult<Unit>
    suspend fun setThemeDark(dark: Boolean?): AppResult<Unit>
    suspend fun setOnboardingSeen(): AppResult<Unit>
}

enum class ConnectivityState { ONLINE, INTERNET_UNAVAILABLE, MOBILE_UNAVAILABLE, AIRPLANE, INTERMITTENT, UNKNOWN }
interface ConnectivityMonitorPort { val state: StateFlow<ConnectivityState> }

enum class LocationQuality { GOOD, DEGRADED, POOR }

data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Float,
    val ageMs: Long,
    val provider: String,
    val isMock: Boolean,
    val quality: LocationQuality,
    val capturedAt: Long,
) {
    companion object {
        /** >100 m or older than maxAge => DEGRADED (still returned); >500 m => POOR. Pure, unit-tested. */
        fun qualityFor(accuracyM: Float, ageMs: Long, maxAgeMs: Long): LocationQuality = when {
            accuracyM > 500f -> LocationQuality.POOR
            accuracyM > 100f || ageMs > maxAgeMs -> LocationQuality.DEGRADED
            else -> LocationQuality.GOOD
        }
    }
}

interface LocationProviderPort {
    val fixes: Flow<LocationFix>
    suspend fun lastFix(maxAgeMs: Long): AppResult<LocationFix>
    suspend fun freshFix(timeoutMs: Long): AppResult<LocationFix>
}

interface CapabilityServicePort {
    val snapshot: StateFlow<CapabilitySnapshot>
    fun refreshNow()
}

interface PackRepositoryPort {
    fun packState(packId: String, version: String): Flow<PackInstallRecord?>
    suspend fun record(record: PackInstallRecord): AppResult<Unit>
    suspend fun active(packId: String): PackInstallRecord?
    suspend fun all(): List<PackInstallRecord>
}

interface SyncQueuePort {
    suspend fun enqueue(item: SyncItem): AppResult<String>
    fun observe(): Flow<List<SyncItem>>
}

// ---- Stage 3: resident intelligence ports (plan §2 frozen contracts) ----

enum class CapabilityId { MODEL, KNOWLEDGE, MAPS, ROUTING, GPS, COMPASS, STORAGE, BATTERY, VOICE, COMMS }

/** Available / Degraded / Unavailable (+detail) per capability. Degraded/Unavailable must degrade, never error callers. */
sealed class CapabilityState {
    data class Available(val detail: String? = null) : CapabilityState()
    data class Degraded(val detail: String) : CapabilityState()
    data class Unavailable(val detail: String) : CapabilityState()
}

/** Registry snapshot wrapping the existing readiness [CapabilitySnapshot] plus per-capability states. */
data class CapabilityRegistrySnapshot(
    val base: CapabilitySnapshot = CapabilitySnapshot(),
    val states: Map<CapabilityId, CapabilityState> = emptyMap(),
    val updatedAt: Long? = null,
) {
    fun state(id: CapabilityId): CapabilityState = states[id] ?: CapabilityState.Unavailable("unknown capability $id")
}

interface CapabilityRegistry {
    val snapshot: StateFlow<CapabilityRegistrySnapshot>
    fun state(id: CapabilityId): CapabilityState
    fun update(base: CapabilitySnapshot, providerStates: Map<CapabilityId, CapabilityState>)
}

data class KnowledgeQuery(
    val text: String,
    val region: String? = null,
    val maxSeverity: Severity? = null,
    val limit: Int = 10,
)

interface KnowledgeRepository {
    suspend fun search(query: KnowledgeQuery): AppResult<List<KnowledgeHit>>
    suspend fun record(id: String, version: String): AppResult<KnowledgeRecord>
}

/** Content-free provenance sink (ids/versions only, never prompt/location/medical text): plan §2/§7. */
interface ProvenanceRecorder {
    fun record(ref: String)
    val recorded: List<String>
}
