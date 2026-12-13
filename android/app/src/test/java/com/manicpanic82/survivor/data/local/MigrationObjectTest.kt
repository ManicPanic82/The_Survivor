package com.manicpanic82.survivor.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pure field check only: a real SQLite migration cannot run on the JVM without
 * Robolectric. The exercised migration path is covered (device-only) by
 * MigrationV1ToV2Test under androidTest, compile-verified in Stage 6.
 */
class MigrationObjectTest {
    @Test fun `migration 1 to 2 endpoints`() {
        assertEquals(1, MIGRATION_1_2.startVersion)
        assertEquals(2, MIGRATION_1_2.endVersion)
    }
}
