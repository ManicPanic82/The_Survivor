package com.manicpanic82.survivor.data.local

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.PackRepositoryPort
import com.manicpanic82.survivor.domain.SyncQueuePort
import com.manicpanic82.survivor.domain.resources.PackInstallRecord
import com.manicpanic82.survivor.domain.resources.PackState
import com.manicpanic82.survivor.domain.resources.PackType
import com.manicpanic82.survivor.domain.resources.SignatureStatus
import com.manicpanic82.survivor.domain.resources.SyncItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class PackRepositoryImpl(private val db: SurvivorDatabase) : PackRepositoryPort {
    // `version` is retained in the port signature for callers, but state is the
    // latest record for the pack: seeded ("0.1.0") and file-installed
    // ("0.1.0-sample") rows coexist (installer demotes the seeded ACTIVE row),
    // so an exact-version query can miss the current record (device bug 2026-12-13).
    override fun packState(packId: String, version: String): Flow<PackInstallRecord?> =
        db.packDao().knowledgeFlow(packId).map { it?.toDomain() }

    override suspend fun record(record: PackInstallRecord): AppResult<Unit> = try {
        if (record.type == PackType.KNOWLEDGE) {
            db.packDao().upsertKnowledge(record.toKnowledgeEntity())
        } else {
            db.packDao().upsertResource(record.toResourceEntity())
            // Also mirror knowledge-type packs into knowledge_packs for UI state queries.
            db.packDao().upsertKnowledge(record.toKnowledgeEntity())
        }
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun active(packId: String): PackInstallRecord? =
        db.packDao().knowledgeActive(packId)?.toDomain() ?: db.packDao().resourceActive(packId)?.toDomain()

    override suspend fun all(): List<PackInstallRecord> =
        (db.packDao().allKnowledge().map { it.toDomain() } + db.packDao().allResource().map { it.toDomain() })
            .distinctBy { "${it.packId}@${it.version}:${it.state}" }

    private fun KnowledgePackEntity.toDomain() = PackInstallRecord(
        packId, version, PackType.KNOWLEDGE, runCatching { PackState.valueOf(state) }.getOrDefault(PackState.INSTALLED),
        source, licence, sha256, sizeBytes, region, minAppVersion, installedPath, createdAt, updatedAt,
        lastValidatedAt, reviewedAt, expiresAt, signatureStatusOf(signatureStatus), failureReason,
    )
    private fun ResourcePackEntity.toDomain() = PackInstallRecord(
        packId, version, runCatching { PackType.valueOf(type) }.getOrDefault(PackType.RESOURCE),
        runCatching { PackState.valueOf(state) }.getOrDefault(PackState.INSTALLED), source, licence, sha256, sizeBytes,
        coverage, minAppVersion, installedPath, createdAt, updatedAt, lastValidatedAt, null, null,
        signatureStatusOf(signatureStatus), failureReason,
    )
    private fun PackInstallRecord.toKnowledgeEntity() = KnowledgePackEntity(
        packId, version, state.name, source, licence, sha256, sizeBytes, region, minAppVersion,
        reviewedAt, expiresAt, installedPath, lastValidatedAt, createdAt, updatedAt, failureReason,
        signatureStatus = signatureStatus.name,
    )
    private fun PackInstallRecord.toResourceEntity() = ResourcePackEntity(
        packId, version, type.name, state.name, region, source, licence, sha256, sizeBytes, minAppVersion,
        dependenciesJson = "[]", installedPath = installedPath, lastValidatedAt = lastValidatedAt,
        createdAt = createdAt, updatedAt = updatedAt, failureReason = failureReason,
        signatureStatus = signatureStatus.name,
    )

    private fun signatureStatusOf(raw: String?): SignatureStatus =
        runCatching { SignatureStatus.valueOf(raw ?: SignatureStatus.UNVERIFIED.name) }
            .getOrDefault(SignatureStatus.UNVERIFIED)
}

class SyncQueueRepositoryImpl(private val db: SurvivorDatabase) : SyncQueuePort {
    override suspend fun enqueue(item: SyncItem): AppResult<String> { return try {
        val key = item.idempotencyKey.ifBlank { UUID.randomUUID().toString() }
        val existing = db.syncQueueDao().byIdempotencyKey(key)
        if (existing != null) return AppResult.Success(existing.operationId) // duplicate ignored (idempotent)
        val opId = UUID.randomUUID().toString()
        db.syncQueueDao().upsert(SyncQueueEntity(
            operationId = opId, idempotencyKey = key, entityType = item.entityType, entityId = item.entityId,
            operation = item.operation, payloadJson = item.payloadJson, baseVersion = item.baseVersion,
            state = "PENDING", isEmergencyData = item.isEmergencyData,
            createdAt = item.createdAt, updatedAt = item.updatedAt))
        AppResult.Success(opId)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) } }

    override fun observe(): Flow<List<SyncItem>> =
        db.syncQueueDao().allFlow().map { list -> list.map {
            SyncItem(it.idempotencyKey, it.entityType, it.entityId, it.operation, it.payloadJson, it.baseVersion, it.isEmergencyData, it.createdAt, it.updatedAt)
        } }
}
