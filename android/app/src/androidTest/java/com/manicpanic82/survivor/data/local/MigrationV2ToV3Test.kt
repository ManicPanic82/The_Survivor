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
 * Device-only instrumented test for Room v2 -> v3 (situations.progress), run via
 * connectedDebugAndroidTest. Creates a v2 database from the exported 2.json schema
 * (packaged into test assets), inserts a situation row, migrates to v3 and asserts
 * the progress column exists while the row is preserved.
 */
@RunWith(AndroidJUnit4::class)
class MigrationV2ToV3Test {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SurvivorDatabase::class.java,
    )

    @Test
    fun migrate2To3_addsProgressColumnAndPreservesSituations() {
        var db = helper.createDatabase(TEST_DB, 2)
        db.execSQL(
            "INSERT INTO situations (id, state, title, startedAt, updatedAt) " +
                "VALUES ('sit-1', 'ACTIVE', 'Preserved situation', 1000, 2000)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 3, true, MIGRATION_2_3)

        var hasProgressColumn = false
        db.query("PRAGMA table_info(situations)").use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == "progress") hasProgressColumn = true
            }
        }
        assertTrue("situations.progress column must exist after migration", hasProgressColumn)

        var preservedTitle: String? = null
        var progress: String? = "sentinel"
        db.query("SELECT title, progress FROM situations WHERE id = 'sit-1'").use { cursor ->
            if (cursor.moveToNext()) {
                preservedTitle = cursor.getString(0)
                progress = cursor.getString(1)
            }
        }
        assertEquals("Preserved situation", preservedTitle)
        assertEquals(null, progress)
        db.close()
    }

    companion object {
        private const val TEST_DB = "migration-test-v2.db"
    }
}
