package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsMappingTest {
    @Test fun `nulls map to safe defaults`() {
        val s = SettingsMapping.settings(null, null, null, null, null, null, null, null)
        assertEquals(AppSettings.DEFAULT_STORAGE_BUDGET_MB, s.storageBudgetMb)
        assertFalse(s.disaster.active); assertFalse(s.allowMeteredDownloads); assertFalse(s.onboardingSeen)
        assertNull(s.themeDark)
    }
    @Test fun `values preserved and blanks dropped`() {
        val s = SettingsMapping.settings(true, true, "Flooding", "14:30", 123L, true, 512, true)
        assertEquals(true, s.themeDark); assertEquals("Flooding", s.disaster.type)
        assertEquals(123L, s.disaster.sinceEpochMs); assertEquals(512, s.storageBudgetMb)
        val blank = SettingsMapping.settings(null, false, "  ", "", null, null, 0, null)
        assertNull(blank.disaster.type); assertEquals(AppSettings.DEFAULT_STORAGE_BUDGET_MB, blank.storageBudgetMb)
    }
}
