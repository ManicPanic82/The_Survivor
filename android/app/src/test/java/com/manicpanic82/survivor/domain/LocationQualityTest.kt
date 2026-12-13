package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LocationQualityTest {
    @Test fun `quality from accuracy and age`() {
        assertEquals(LocationQuality.GOOD, LocationFix.qualityFor(20f, 1_000L, 60_000L))
        assertEquals(LocationQuality.DEGRADED, LocationFix.qualityFor(150f, 1_000L, 60_000L))
        assertEquals(LocationQuality.DEGRADED, LocationFix.qualityFor(20f, 120_000L, 60_000L))
        assertEquals(LocationQuality.POOR, LocationFix.qualityFor(900f, 1_000L, 60_000L))
    }
}
