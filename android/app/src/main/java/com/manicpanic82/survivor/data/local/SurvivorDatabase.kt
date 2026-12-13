package com.manicpanic82.survivor.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SituationEntity::class, SituationTaskEntity::class, SessionEntity::class, MessageEntity::class,
        KnowledgePackEntity::class, KnowledgeEntryEntity::class, ResourcePackEntity::class,
        WaypointEntity::class, LocationSnapshotEntity::class, EmergencyContactEntity::class,
        PreparednessItemEntity::class, SyncQueueEntity::class, ReadinessCheckEntity::class, AppStateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SurvivorDatabase : RoomDatabase() {
    abstract fun situationDao(): SituationDao
    abstract fun situationTaskDao(): SituationTaskDao
    abstract fun messageDao(): MessageDao
    abstract fun waypointDao(): WaypointDao
    abstract fun locationSnapshotDao(): LocationSnapshotDao
    abstract fun packDao(): PackDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun readinessDao(): ReadinessDao
    abstract fun appStateDao(): AppStateDao
    abstract fun knowledgeEntryDao(): KnowledgeEntryDao
    abstract fun preparednessDao(): PreparednessDao
    abstract fun emergencyContactDao(): EmergencyContactDao

    companion object {
        // v1 only. Next schema change MUST add an explicit Migration(1, 2) here — no destructive fallback.
        fun provide(context: Context): SurvivorDatabase =
            Room.databaseBuilder(context.applicationContext, SurvivorDatabase::class.java, "survivor.db").build()
    }
}
