package com.manicpanic82.survivor.domain

import com.manicpanic82.survivor.domain.resources.ConflictDecision
import com.manicpanic82.survivor.domain.resources.StorageBudgetPolicy
import com.manicpanic82.survivor.domain.resources.SyncConflictPolicy
import com.manicpanic82.survivor.domain.resources.SyncItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncPolicyTest {
    private fun item(key: String, emergency: Boolean, updated: Long) =
        SyncItem(key, "situation", "s1", "UPSERT", "{}", 1L, emergency, updated, updated)

    @Test fun `local emergency wins even against newer remote`() {
        assertEquals(ConflictDecision.KEEP_LOCAL,
            SyncConflictPolicy.decide(item("k1", true, 100L), item("k2", true, 999L)))
    }
    @Test fun `remote newer wins for non-emergency`() {
        assertEquals(ConflictDecision.APPLY_REMOTE,
            SyncConflictPolicy.decide(item("k1", false, 100L), item("k2", false, 999L)))
        assertEquals(ConflictDecision.KEEP_LOCAL,
            SyncConflictPolicy.decide(item("k1", false, 999L), item("k2", false, 100L)))
    }
    @Test fun `duplicate idempotency key ignored`() {
        assertEquals(ConflictDecision.DUPLICATE_IGNORED,
            SyncConflictPolicy.decide(item("dup", false, 1L), item("dup", false, 999L)))
        assertTrue(SyncConflictPolicy.isDuplicate(setOf("dup"), "dup"))
        assertFalse(SyncConflictPolicy.isDuplicate(setOf("dup"), "other"))
    }
    @Test fun `storage budget policy`() {
        assertTrue(StorageBudgetPolicy.canInstall(10_000L, 5_000L, 20_000L))
        assertFalse(StorageBudgetPolicy.canInstall(1_000L, 5_000L, 20_000L))
        assertFalse(StorageBudgetPolicy.canInstall(10_000L, 5_000L, 8_000L, alreadyUsedBytes = 5_000L))
    }
}
