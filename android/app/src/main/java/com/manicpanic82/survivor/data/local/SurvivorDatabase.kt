package com.manicpanic82.survivor.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v1 -> v2 (Stage 6): adds the durable nearby store-forward table. The CREATE TABLE
 * below must match the generated createSql for nearby_messages in schemas/2.json
 * exactly (verified against the exported schema after the build).
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `nearby_messages` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`bodyText` TEXT NOT NULL, `latitude` REAL, `longitude` REAL, `accuracyM` REAL, " +
                "`createdAt` INTEGER NOT NULL, `expiresAt` INTEGER NOT NULL, `senderLabel` TEXT NOT NULL, " +
                "`state` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

/**
 * v2 -> v3: adds situations.progress (encoded assessment step/answers) so a
 * restored ACTIVE situation resumes where it left off instead of restarting
 * at Question 1 (lost-person acceptance run, CPH2307, 2026-12-13).
 */
val MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `situations` ADD COLUMN `progress` TEXT DEFAULT NULL")
    }
}

/**
 * v3 -> v4: persists the pack signature verification result (D6b) so an installed pack's
 * VERIFIED/UNVERIFIED/INVALID status survives restarts instead of being re-mapped to
 * UNVERIFIED on every read. Nullable with no SQL default, so existing rows read as
 * UNVERIFIED (the pre-signing behaviour).
 */
val MIGRATION_3_4: Migration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `knowledge_packs` ADD COLUMN `signatureStatus` TEXT")
        db.execSQL("ALTER TABLE `resource_packs` ADD COLUMN `signatureStatus` TEXT")
    }
}

@Database(
    entities = [
        SituationEntity::class, SituationTaskEntity::class, SessionEntity::class, MessageEntity::class,
        KnowledgePackEntity::class, KnowledgeEntryEntity::class, ResourcePackEntity::class,
        WaypointEntity::class, LocationSnapshotEntity::class, EmergencyContactEntity::class,
        PreparednessItemEntity::class, SyncQueueEntity::class, ReadinessCheckEntity::class, AppStateEntity::class,
        NearbyMessagesEntity::class,
    ],
    version = 4,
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
    abstract fun nearbyMessageDao(): NearbyMessageDao

    companion object {
        // Explicit migrations only — NO destructive fallback anywhere (ADR-0002).
        fun provide(context: Context): SurvivorDatabase =
            Room.databaseBuilder(context.applicationContext, SurvivorDatabase::class.java, "survivor.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
