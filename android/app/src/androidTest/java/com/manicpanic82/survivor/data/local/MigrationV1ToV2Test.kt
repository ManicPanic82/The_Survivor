package com.manicpanic82.survivor.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device-only instrumented test (run via connectedDebugAndroidTest; verified on
 * emulator API 33 on 2026-12-13). Creates a v1 database from the exported 1.json
 * schema (packaged into test assets via the androidTest sourceSet in
 * build.gradle.kts), inserts a minimal situation row, migrates to v2 and
 * asserts nearby_messages exists while the situation row is preserved.
 */
@RunWith(AndroidJUnit4::class)
class MigrationV1ToV2Test {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SurvivorDatabase::class.java,
    )

    @Test
    fun migrate1To2_createsNearbyTableAndPreservesSituations() {
        var db = helper.createDatabase(TEST_DB, 1)
        db.execSQL(
            "INSERT INTO situations (id, state, title, startedAt, updatedAt) " +
                "VALUES ('sit-1', 'ACTIVE', 'Preserved situation', 1000, 2000)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)

        var tableFound = false
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'nearby_messages'")
            .use { cursor ->
                tableFound = cursor.moveToNext() && cursor.getString(0) == "nearby_messages"
            }
        assertTrue("nearby_messages table must exist after migration", tableFound)

        var preservedTitle: String? = null
        db.query("SELECT title FROM situations WHERE id = 'sit-1'").use { cursor ->
            if (cursor.moveToNext()) preservedTitle = cursor.getString(0)
        }
        assertEquals("Preserved situation", preservedTitle)
        db.close()
    }

    companion object {
        private const val TEST_DB = "migration-test.db"
    }
}
