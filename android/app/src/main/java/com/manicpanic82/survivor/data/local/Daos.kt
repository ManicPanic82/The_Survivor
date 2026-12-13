package com.manicpanic82.survivor.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SituationDao {
    @Query("SELECT * FROM situations WHERE id = :id") suspend fun byId(id: String): SituationEntity?
    @Query("SELECT * FROM situations WHERE state = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    fun activeFlow(): Flow<SituationEntity?>
    @Query("SELECT * FROM situations WHERE state = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    suspend fun active(): SituationEntity?
    @Query("SELECT * FROM situations ORDER BY startedAt DESC") fun allFlow(): Flow<List<SituationEntity>>
    // Backup export (Stage 6): deterministic creation order.
    @Query("SELECT * FROM situations ORDER BY startedAt ASC, id ASC") suspend fun all(): List<SituationEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: SituationEntity)
    @Update suspend fun update(e: SituationEntity)
}

@Dao
interface SituationTaskDao {
    @Query("SELECT * FROM situation_tasks WHERE situationId = :sid ORDER BY createdAt ASC")
    fun bySituationFlow(sid: String): Flow<List<SituationTaskEntity>>
    @Query("SELECT * FROM situation_tasks WHERE situationId = :sid ORDER BY createdAt ASC")
    suspend fun bySituation(sid: String): List<SituationTaskEntity>
    @Query("SELECT * FROM situation_tasks WHERE id = :id") suspend fun byId(id: String): SituationTaskEntity?
    @Query("SELECT * FROM situation_tasks ORDER BY createdAt ASC, id ASC") suspend fun all(): List<SituationTaskEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: SituationTaskEntity)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE sessionId = :sid ORDER BY createdAt ASC, id ASC")
    fun bySessionFlow(sid: String): Flow<List<MessageEntity>>
    @Query("SELECT * FROM messages WHERE sessionId = :sid ORDER BY createdAt ASC, id ASC")
    suspend fun bySession(sid: String): List<MessageEntity>
    @Query("SELECT * FROM messages ORDER BY createdAt ASC, id ASC") suspend fun allMessages(): List<MessageEntity>
    @Query("SELECT * FROM sessions ORDER BY createdAt ASC, id ASC") suspend fun allSessions(): List<SessionEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: MessageEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun ensureSession(e: SessionEntity)
}

@Dao
interface WaypointDao {
    @Query("SELECT * FROM waypoints ORDER BY createdAt ASC") fun allFlow(): Flow<List<WaypointEntity>>
    @Query("SELECT * FROM waypoints ORDER BY createdAt ASC") suspend fun all(): List<WaypointEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: WaypointEntity)
}

@Dao
interface LocationSnapshotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: LocationSnapshotEntity)
    @Query("SELECT * FROM location_snapshots ORDER BY capturedAt DESC LIMIT 1") suspend fun latest(): LocationSnapshotEntity?
}

@Dao
interface PackDao {
    // Latest record for the pack (any version): the DB-seeded row ("0.1.0") and the
    // file-installed pack ("0.1.0-sample") are different versions of the same pack,
    // and Settings must show whichever is current, not an exact-version miss.
    // ACTIVE first, then newest: installer demotes the previous ACTIVE row with the
    // same `now` timestamp as the new ACTIVE record, so updatedAt alone ties.
    @Query("SELECT * FROM knowledge_packs WHERE packId = :packId ORDER BY CASE WHEN state = 'ACTIVE' THEN 0 ELSE 1 END, updatedAt DESC LIMIT 1")
    fun knowledgeFlow(packId: String): Flow<KnowledgePackEntity?>
    @Query("SELECT * FROM knowledge_packs WHERE packId = :packId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun knowledgeLatest(packId: String): KnowledgePackEntity?
    @Query("SELECT * FROM knowledge_packs WHERE packId = :packId AND version = :version")
    suspend fun knowledgeByIdVersion(packId: String, version: String): KnowledgePackEntity?
    @Query("SELECT * FROM knowledge_packs WHERE packId = :packId AND state = 'ACTIVE' ORDER BY updatedAt DESC LIMIT 1")
    suspend fun knowledgeActive(packId: String): KnowledgePackEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertKnowledge(e: KnowledgePackEntity)
    @Query("SELECT * FROM resource_packs WHERE packId = :packId AND version = :version")
    fun resourceFlow(packId: String, version: String): Flow<ResourcePackEntity?>
    @Query("SELECT * FROM resource_packs WHERE packId = :packId AND state = 'ACTIVE' ORDER BY updatedAt DESC LIMIT 1")
    suspend fun resourceActive(packId: String): ResourcePackEntity?
    @Query("SELECT * FROM resource_packs ORDER BY updatedAt DESC") suspend fun allResource(): List<ResourcePackEntity>
    @Query("SELECT * FROM knowledge_packs ORDER BY updatedAt DESC") suspend fun allKnowledge(): List<KnowledgePackEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertResource(e: ResourcePackEntity)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC") fun allFlow(): Flow<List<SyncQueueEntity>>
    @Query("SELECT * FROM sync_queue WHERE idempotencyKey = :key LIMIT 1") suspend fun byIdempotencyKey(key: String): SyncQueueEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: SyncQueueEntity)
}

@Dao
interface ReadinessDao {
    @Query("SELECT * FROM readiness_checks ORDER BY checkKey ASC") fun allFlow(): Flow<List<ReadinessCheckEntity>>
    @Query("SELECT MAX(checkedAt) FROM readiness_checks") suspend fun lastRunAt(): Long?
    @Query("SELECT * FROM readiness_checks ORDER BY checkKey ASC") suspend fun all(): List<ReadinessCheckEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: ReadinessCheckEntity)
}

@Dao
interface KnowledgeEntryDao {
    @Query("SELECT COUNT(*) FROM knowledge_entries") suspend fun count(): Int
    @Query("SELECT * FROM knowledge_entries ORDER BY entryId ASC") suspend fun all(): List<KnowledgeEntryEntity>
    @Query("SELECT * FROM knowledge_entries WHERE entryId = :entryId ORDER BY packVersion DESC LIMIT 1")
    suspend fun byId(entryId: String): KnowledgeEntryEntity?
    @Query("SELECT * FROM knowledge_entries WHERE entryId = :entryId AND packVersion = :version LIMIT 1")
    suspend fun byIdVersion(entryId: String, version: String): KnowledgeEntryEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: KnowledgeEntryEntity)
}

@Dao
interface PreparednessDao {
    @Query("SELECT * FROM preparedness_items WHERE listKind = :kind ORDER BY createdAt ASC")
    fun byKindFlow(kind: String): Flow<List<PreparednessItemEntity>>

    @Query("SELECT * FROM preparedness_items ORDER BY createdAt ASC, id ASC") suspend fun all(): List<PreparednessItemEntity>
    @Query("SELECT * FROM preparedness_items ORDER BY createdAt ASC") fun allFlow(): Flow<List<PreparednessItemEntity>>
    @Query("SELECT * FROM preparedness_items WHERE id = :id") suspend fun byId(id: String): PreparednessItemEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: PreparednessItemEntity)
    @Delete suspend fun delete(e: PreparednessItemEntity)
}

@Dao
interface EmergencyContactDao {
    @Query("SELECT * FROM emergency_contacts ORDER BY createdAt ASC, id ASC") suspend fun all(): List<EmergencyContactEntity>
    @Query("SELECT * FROM emergency_contacts ORDER BY createdAt ASC") fun allFlow(): Flow<List<EmergencyContactEntity>>
    @Query("SELECT * FROM emergency_contacts WHERE id = :id") suspend fun byId(id: String): EmergencyContactEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: EmergencyContactEntity)
    @Delete suspend fun delete(e: EmergencyContactEntity)
}

@Dao
interface NearbyMessageDao {
    /** Insert-if-absent: returns -1 when the id already exists (dedup-by-id, never overwrites). */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIgnore(e: NearbyMessagesEntity): Long
    @Query("SELECT * FROM nearby_messages WHERE id = :id") suspend fun byId(id: String): NearbyMessagesEntity?
    @Query("SELECT * FROM nearby_messages WHERE state = :state ORDER BY createdAt ASC") suspend fun byStateOrderByCreated(state: String): List<NearbyMessagesEntity>
    @Query("SELECT * FROM nearby_messages ORDER BY createdAt ASC, id ASC") suspend fun allOrderByCreated(): List<NearbyMessagesEntity>
    @Query("UPDATE nearby_messages SET state = :state, updatedAt = :nowEpochMs WHERE id = :id") suspend fun updateState(id: String, state: String, nowEpochMs: Long): Int
    /**
     * Cleanup of already-terminal expired rows strictly older than [cutoffEpochMs].
     * Does NOT delete live QUEUED/SENT rows: expiry of live rows is the sweep's job
     * (state -> EXPIRED), matching the in-memory store semantics.
     */
    @Query("DELETE FROM nearby_messages WHERE state = 'EXPIRED' AND expiresAt < :cutoffEpochMs") suspend fun deleteExpiredOlderThan(cutoffEpochMs: Long): Int
}

@Dao
interface AppStateDao {
    @Query("SELECT * FROM app_state WHERE id = 'singleton'") fun flow(): Flow<AppStateEntity?>
    @Query("SELECT * FROM app_state WHERE id = 'singleton'") suspend fun get(): AppStateEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: AppStateEntity)
}
