package com.manicpanic82.survivor.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntegrityMappingTest {
    @Test fun `single ok row is Ok`() {
        assertEquals(IntegrityStatus.Ok, mapQuickCheck(listOf("ok")))
        assertEquals(IntegrityStatus.Ok, mapQuickCheck(listOf("  ok  ")))
    }

    @Test fun `single error row is Corrupt with detail`() {
        val result = mapQuickCheck(listOf("*** in database main ***"))
        assertTrue(result is IntegrityStatus.Corrupt)
        assertEquals("*** in database main ***", (result as IntegrityStatus.Corrupt).detail)
    }

    @Test fun `multi-row with second not ok is Corrupt`() {
        val result = mapQuickCheck(listOf("ok", "row 12 missing from index"))
        assertTrue(result is IntegrityStatus.Corrupt)
        assertEquals("row 12 missing from index", (result as IntegrityStatus.Corrupt).detail)
    }

    @Test fun `empty rows are Unknown not Ok`() {
        assertEquals(IntegrityStatus.Unknown, mapQuickCheck(emptyList()))
    }
}
