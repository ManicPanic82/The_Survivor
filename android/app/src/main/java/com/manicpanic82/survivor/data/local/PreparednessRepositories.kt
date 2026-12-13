package com.manicpanic82.survivor.data.local

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.preparedness.EmergencyContactDraft
import com.manicpanic82.survivor.domain.preparedness.EmergencyContactRepositoryPort
import com.manicpanic82.survivor.domain.preparedness.PreparedItem
import com.manicpanic82.survivor.domain.preparedness.PreparedKind
import com.manicpanic82.survivor.domain.preparedness.PreparednessRepositoryPort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed preparedness (Phase 11 minimal). v1 entity stores expiry as TEXT; we persist the epoch-day as its decimal string. */
class PreparednessRepositoryImpl(private val db: SurvivorDatabase) : PreparednessRepositoryPort {
    override fun items(kind: PreparedKind): Flow<List<PreparedItem>> =
        db.preparednessDao().byKindFlow(kind.name).map { list -> list.map { it.toDomain() } }

    override fun allItems(): Flow<List<PreparedItem>> =
        db.preparednessDao().allFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun add(item: PreparedItem): AppResult<Unit> = try {
        if (item.label.isBlank()) AppResult.Failure(DomainError.ValidationDenied)
        else { db.preparednessDao().upsert(item.toEntity()); AppResult.Success(Unit) }
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun toggleDone(id: String, done: Boolean): AppResult<Unit> = try {
        val existing = db.preparednessDao().byId(id) ?: return AppResult.Failure(DomainError.ValidationDenied)
        db.preparednessDao().upsert(existing.copy(done = done, updatedAt = System.currentTimeMillis()))
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun delete(id: String): AppResult<Unit> = try {
        val existing = db.preparednessDao().byId(id) ?: return AppResult.Failure(DomainError.ValidationDenied)
        db.preparednessDao().delete(existing)
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    private fun PreparednessItemEntity.toDomain() = PreparedItem(
        id = id, label = label,
        kind = runCatching { PreparedKind.valueOf(listKind) }.getOrDefault(PreparedKind.CHECKLIST),
        quantity = quantity, expiryEpochDay = expiryDate?.toLongOrNull(), done = done,
        createdAt = createdAt, updatedAt = updatedAt,
    )

    private fun PreparedItem.toEntity() = PreparednessItemEntity(
        id = id, listKind = kind.name, label = label, quantity = quantity,
        expiryDate = expiryEpochDay?.toString(), done = done,
        createdAt = createdAt, updatedAt = updatedAt,
    )
}

/** Room-backed emergency contacts (local only). The dial string is stored in the entity's phoneLabel column (v1 schema). */
class EmergencyContactRepositoryImpl(private val db: SurvivorDatabase) : EmergencyContactRepositoryPort {
    override fun contacts(): Flow<List<EmergencyContactDraft>> =
        db.emergencyContactDao().allFlow().map { list -> list.map { it.toDomain() } }

    override suspend fun add(contact: EmergencyContactDraft): AppResult<Unit> = try {
        if (contact.name.isBlank() || contact.phoneNumber.isBlank()) AppResult.Failure(DomainError.ValidationDenied)
        else { db.emergencyContactDao().upsert(contact.toEntity()); AppResult.Success(Unit) }
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    override suspend fun delete(id: String): AppResult<Unit> = try {
        val existing = db.emergencyContactDao().byId(id) ?: return AppResult.Failure(DomainError.ValidationDenied)
        db.emergencyContactDao().delete(existing)
        AppResult.Success(Unit)
    } catch (e: Exception) { AppResult.Failure(DomainError.CorruptResource) }

    private fun EmergencyContactEntity.toDomain() = EmergencyContactDraft(
        id = id, name = name, phoneNumber = phoneLabel ?: "", note = note,
        createdAt = createdAt, updatedAt = updatedAt,
    )

    private fun EmergencyContactDraft.toEntity() = EmergencyContactEntity(
        id = id, name = name, phoneLabel = phoneNumber, note = note,
        createdAt = createdAt, updatedAt = updatedAt,
    )
}
