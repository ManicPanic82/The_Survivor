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
 * Device-only instrumented test for Room v3 -> v4 (pack signature status persistence, D6b),
 * run via connectedDebugAndroidTest. Creates a v3 database from the exported 3.json schema
 * (packaged into test assets), inserts a pack row, migrates to v4 and asserts the new
 * signatureStatus columns exist, default to NULL (= UNVERIFIED) and the row is preserved.
 */
@RunWith(AndroidJUnit4::class)
class MigrationV3ToV4Test {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SurvivorDatabase::class.java,
    )

    @Test
    fun migrate3To4_addsSignatureStatusAndPreservesPacks() {
        var db = helper.createDatabase(TEST_DB, 3)
        db.execSQL(
            "INSERT INTO knowledge_packs (packId, version, state, source, licence, sizeBytes, minAppVersion, createdAt, updatedAt) " +
                "VALUES ('sample-knowledge', '0.1.0-sample', 'ACTIVE', 'test', 'test', 1322, '0.1.0', 1000, 2000)"
        )
        db.close()

        db = helper.runMigrationsAndValidate(TEST_DB, 4, true, MIGRATION_3_4)

        assertTrue(hasColumn(db, "knowledge_packs", "signatureStatus"))
        assertTrue(hasColumn(db, "resource_packs", "signatureStatus"))

        var preservedVersion: String? = null
        var signatureStatus: String? = "sentinel"
        db.query("SELECT version, signatureStatus FROM knowledge_packs WHERE packId = 'sample-knowledge'").use { cursor ->
            if (cursor.moveToNext()) {
                preservedVersion = cursor.getString(0)
                signatureStatus = cursor.getString(1)
            }
        }
        assertEquals("0.1.0-sample", preservedVersion)
        assertEquals(null, signatureStatus)
        db.close()
    }

    private fun hasColumn(db: androidx.sqlite.db.SupportSQLiteDatabase, table: String, column: String): Boolean {
        db.query("PRAGMA table_info($table)").use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == column) return true
            }
        }
        return false
    }

    companion object {
        private const val TEST_DB = "migration-test-v3.db"
    }
}
