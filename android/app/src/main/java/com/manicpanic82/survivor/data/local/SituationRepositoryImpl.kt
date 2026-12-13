package com.manicpanic82.survivor.data.local

import androidx.room.withTransaction
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.LocationQuality
import com.manicpanic82.survivor.domain.LocationSnapshotRecord
import com.manicpanic82.survivor.domain.LocationSnapshotRepositoryPort
import com.manicpanic82.survivor.domain.MessageRepositoryPort
import com.manicpanic82.survivor.domain.MessageRole
import com.manicpanic82.survivor.domain.ReadinessCheckStatus
import com.manicpanic82.survivor.domain.ReadinessRepositoryPort
import com.manicpanic82.survivor.domain.Situation
import com.manicpanic82.survivor.domain.SituationRepositoryPort
import com.manicpanic82.survivor.domain.SituationRules
import com.manicpanic82.survivor.domain.SituationState
import com.manicpanic82.survivor.domain.SituationTask
import com.manicpanic82.survivor.domain.StoredMessage
import com.manicpanic82.survivor.domain.StoredReadinessCheck
import com.manicpanic82.survivor.domain.SituationCheckpoint
import com.manicpanic82.survivor.domain.TaskState
import com.manicpanic82.survivor.domain.WaypointRepositoryPort
import com.manicpanic82.survivor.domain.StoredWaypoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class SituationRepositoryImpl(private val db: SurvivorDatabase) : SituationRepositoryPort {
    override val active: Flow<Situation?> = db.situationDao().activeFlow().map { it?.toDomain() }

    override suspend fun activeOrNull(): AppResult<Situation?> =
        try { AppResult.Success(db.situationDao().active()?.toDomain()) }
        catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun createOrRestore(title: String, now: Long): AppResult<Situation> = try {
        val result = db.withTransaction {
            val existingActive = db.situationDao().active()
            if (existingActive != null) {
                // Restore wins (process-death): never create a second ACTIVE.
                existingActive.toDomain()
            } else {
                val entity = SituationEntity(
                    id = UUID.randomUUID().toString(), state = SituationState.ACTIVE.name,
                    title = title, startedAt = now, updatedAt = now,
                )
                db.situationDao().upsert(entity)
                db.appStateDao().upsert(AppStateEntity(activeSituationId = entity.id, updatedAt = now))
                entity.toDomain()
            }
        }
        AppResult.Success(result)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun save(situation: Situation, checkpoint: SituationCheckpoint?): AppResult<Unit> = try {
        db.withTransaction {
            val prev = db.situationDao().byId(situation.id)
            // Enforce max-one-ACTIVE inside tx using domain rules.
            if (situation.state == SituationState.ACTIVE) {
                val others = listOfNotNull(db.situationDao().active()).filter { it.id != situation.id }
                val asDomain = others.map { it.toDomain() }
                if (SituationRules.hasActive(asDomain)) return@withTransaction
            }
            db.situationDao().upsert(situation.toEntity(prev?.startedAt ?: situation.createdAt, System.currentTimeMillis()))
            if (situation.state == SituationState.ACTIVE) {
                db.appStateDao().upsert(AppStateEntity(activeSituationId = situation.id, updatedAt = System.currentTimeMillis()))
            } else if (situation.state == SituationState.CLOSED) {
                val cur = db.appStateDao().get()
                db.appStateDao().upsert((cur ?: AppStateEntity(updatedAt = System.currentTimeMillis())).copy(activeSituationId = null, updatedAt = System.currentTimeMillis()))
            }
        }
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun appendCheckpoint(checkpoint: SituationCheckpoint): AppResult<Unit> = try {
        db.withTransaction {
            val cur = db.situationDao().byId(checkpoint.situationId) ?: return@withTransaction
            // Persist checkpoint: advance updatedAt and record the latest checkpoint note/step in userSummary (v1 restore marker).
            db.situationDao().upsert(cur.copy(updatedAt = checkpoint.at, userSummary = "${checkpoint.note} (step ${checkpoint.stepIndex ?: -1})"))
            db.appStateDao().upsert((db.appStateDao().get() ?: AppStateEntity(updatedAt = System.currentTimeMillis())).copy(activeSituationId = checkpoint.situationId, updatedAt = checkpoint.at))
        }
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun transition(id: String, next: SituationState): AppResult<Unit> {
        val e = db.situationDao().byId(id) ?: return AppResult.Failure(DomainError.ValidationDenied)
        val domain = e.toDomain()
        if (!domain.transitionTo(next)) return AppResult.Failure(DomainError.ValidationDenied)
        return save(domain)
    }

    override suspend fun transitionTask(situationId: String, taskId: String, next: TaskState): AppResult<Unit> {
        val e = db.situationTaskDao().byId(taskId) ?: return AppResult.Failure(DomainError.ValidationDenied)
        val domain = e.toDomain()
        if (!domain.transitionTo(next)) return AppResult.Failure(DomainError.ValidationDenied)
        db.situationTaskDao().upsert(domain.toEntity(situationId, e.createdAt))
        return AppResult.Success(Unit)
    }

    override suspend fun tasks(situationId: String): List<SituationTask> =
        db.situationTaskDao().bySituation(situationId).map { it.toDomain() }

    private fun SituationEntity.toDomain() = Situation(
        id = id, state = runCatching { SituationState.valueOf(state) }.getOrDefault(SituationState.PAUSED),
        createdAt = startedAt, title = title, progress = progress,
    )
    private fun Situation.toEntity(startedAt: Long, now: Long) = SituationEntity(
        id = id, state = state.name, title = title, progress = progress, startedAt = startedAt, updatedAt = now,
        closedAt = if (state == SituationState.CLOSED) now else null,
    )
    private fun SituationTaskEntity.toDomain() = SituationTask(
        id = id, title = instruction,
        state = runCatching { TaskState.valueOf(state) }.getOrDefault(TaskState.PROPOSED),
        provenanceRef = provenanceRef,
    )
    private fun SituationTask.toEntity(sid: String, createdAt: Long) = SituationTaskEntity(
        id = id, situationId = sid, kind = "GENERAL", state = state.name, instruction = title,
        provenanceRef = provenanceRef, createdAt = createdAt, updatedAt = System.currentTimeMillis(),
    )
}

class MessageRepositoryImpl(private val db: SurvivorDatabase) : MessageRepositoryPort {
    override fun messages(sessionId: String): Flow<List<StoredMessage>> =
        db.messageDao().bySessionFlow(sessionId).map { list -> list.map { it.toDomain() } }
    override suspend fun append(message: StoredMessage): AppResult<Unit> = try {
        db.messageDao().ensureSession(SessionEntity(message.sessionId, message.createdAt, message.createdAt))
        db.messageDao().upsert(message.toEntity())
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }
    private fun MessageEntity.toDomain() = StoredMessage(
        id, sessionId, runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.USER), body,
        createdAt, provenanceType = provenanceType?.let { runCatching { com.manicpanic82.survivor.domain.ProvenanceType.valueOf(it) }.getOrNull() },
        knowledgeRefId = knowledgeRefId, knowledgePackVersion = knowledgePackVersion, modelId = modelId,
    )
    private fun StoredMessage.toEntity() = MessageEntity(
        id, sessionId, role.name, body, provenanceType?.name, knowledgeRefId, knowledgePackVersion, modelId, createdAt, updatedAt = createdAt,
    )
}

class WaypointRepositoryImpl(private val db: SurvivorDatabase) : WaypointRepositoryPort {
    override val waypoints: Flow<List<StoredWaypoint>> =
        db.waypointDao().allFlow().map { list -> list.map { it.toDomain() } }
    override suspend fun add(waypoint: StoredWaypoint): AppResult<Unit> = try {
        db.waypointDao().upsert(waypoint.toEntity()); AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }
    override suspend fun all(): List<StoredWaypoint> = db.waypointDao().all().map { it.toDomain() }
    private fun WaypointEntity.toDomain() = StoredWaypoint(
        id, name, createdAt, updatedAt, latitude, longitude, accuracyM,
        source = runCatching { com.manicpanic82.survivor.domain.WaypointSource.valueOf(source) }.getOrDefault(com.manicpanic82.survivor.domain.WaypointSource.MANUAL), note,
    )
    private fun StoredWaypoint.toEntity() = WaypointEntity(id, name, latitude, longitude, accuracyM, source.name, note, createdAt, updatedAt)
}

class LocationSnapshotRepositoryImpl(private val db: SurvivorDatabase) : LocationSnapshotRepositoryPort {
    override suspend fun save(snapshot: LocationSnapshotRecord): AppResult<Unit> = try {
        db.locationSnapshotDao().upsert(LocationSnapshotEntity(
            snapshot.id, snapshot.latitude, snapshot.longitude, snapshot.accuracyM, snapshot.bearingDeg,
            snapshot.provider, snapshot.quality.name, snapshot.isMock, snapshot.capturedAt, System.currentTimeMillis()))
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }
    override suspend fun latest(): LocationSnapshotRecord? = db.locationSnapshotDao().latest()?.let {
        LocationSnapshotRecord(it.id, it.latitude, it.longitude, it.accuracyM, it.bearingDeg, it.provider, it.capturedAt,
            quality = runCatching { LocationQuality.valueOf(it.quality) }.getOrDefault(LocationQuality.DEGRADED), isMock = it.isMock)
    }
}

class ReadinessRepositoryImpl(private val db: SurvivorDatabase) : ReadinessRepositoryPort {
    override fun checks(): Flow<List<StoredReadinessCheck>> =
        db.readinessDao().allFlow().map { list -> list.map { StoredReadinessCheck(it.checkKey, runCatching { ReadinessCheckStatus.valueOf(it.status) }.getOrDefault(ReadinessCheckStatus.UNKNOWN), it.detail, it.checkedAt) } }
    override suspend fun saveAll(checks: List<StoredReadinessCheck>): AppResult<Unit> = try {
        checks.forEach { db.readinessDao().upsert(ReadinessCheckEntity(it.checkKey, it.status.name, it.detail, it.checkedAt)) }
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }
    override suspend fun lastRunAt(): Long? = db.readinessDao().lastRunAt()
}
