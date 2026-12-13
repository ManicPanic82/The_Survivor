package com.manicpanic82.survivor.domain.environment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DaylightCalculatorTest {
    private fun epochDay(y: Int, m: Int, d: Int): Long = LocalDate.of(y, m, d).toEpochDay()

    // Reference: London 2026-06-21 sunrise ~04:43 BST = 03:43 UTC, sunset ~21:21 BST = 20:21 UTC
    // (standard almanac values; NOAA simplified algorithm agreed to within ~20 minutes).
    @Test fun `london summer solstice sunrise and sunset within tolerance`() {
        val r = DaylightCalculator.calculate(51.5074, -0.1278, epochDay(2026, 6, 21))
        assertTrue(r is DaylightResult.Normal)
        r as DaylightResult.Normal
        assertEquals((3 * 60 + 43).toDouble(), r.sunriseUtcMinutes.toDouble(), 20.0)
        assertEquals((20 * 60 + 21).toDouble(), r.sunsetUtcMinutes.toDouble(), 20.0)
        assertTrue(r.daylightMinutes in 16 * 60..17 * 60)
    }

    @Test fun `equator equinox sunrise near 0600 UTC at lon zero`() {
        val r = DaylightCalculator.calculate(0.0, 0.0, epochDay(2026, 3, 20))
        assertTrue(r is DaylightResult.Normal)
        r as DaylightResult.Normal
        assertEquals((6 * 60).toDouble(), r.sunriseUtcMinutes.toDouble(), 25.0)
        assertEquals((18 * 60).toDouble(), r.sunsetUtcMinutes.toDouble(), 25.0)
        assertTrue(r.daylightMinutes in 11 * 60..13 * 60)
    }

    @Test fun `polar day in june and polar night in december at lat 89`() {
        assertEquals(
            DaylightResult.PolarDay,
            DaylightCalculator.calculate(89.0, 0.0, epochDay(2026, 6, 21)),
        )
        assertEquals(
            DaylightResult.PolarNight,
            DaylightCalculator.calculate(89.0, 0.0, epochDay(2026, 12, 21)),
        )
    }

    @Test fun `daylight minutes stay sane across latitudes and seasons`() {
        for (lat in listOf(-60.0, -30.0, 0.0, 30.0, 60.0)) {
            for (month in listOf(1, 4, 7, 10)) {
                val r = DaylightCalculator.calculate(lat, 10.0, epochDay(2026, month, 15))
                if (r is DaylightResult.Normal) {
                    assertTrue("lat $lat month $month daylight ${r.daylightMinutes}", r.daylightMinutes in 0..24 * 60)
                    assertTrue(r.sunsetUtcMinutes != r.sunriseUtcMinutes)
                }
            }
        }
    }

    @Test fun `isDaylight midday true midnight false at equator`() {
        val noonMs = epochDay(2026, 3, 20) * 86_400_000L + 12L * 3_600_000L
        val midnightMs = epochDay(2026, 3, 20) * 86_400_000L
        assertTrue(DaylightCalculator.isDaylight(noonMs, 0.0, 0.0))
        assertTrue(!DaylightCalculator.isDaylight(midnightMs, 0.0, 0.0))
    }

    @Test fun `civil conversion sanity via day of year`() {
        // 2024 is a leap year: 2024-12-31 is day 366; 2026-06-21 is day 172.
        assertEquals(366, DaylightCalculator.dayOfYear(2024, 12, 31))
        assertEquals(172, DaylightCalculator.dayOfYear(2026, 6, 21))
        val (y, m, d) = DaylightCalculator.civilFromDays(epochDay(2026, 6, 21))
        assertEquals(2026, y); assertEquals(6, m); assertEquals(21, d)
        val (y2, m2, d2) = DaylightCalculator.civilFromDays(epochDay(1970, 1, 1))
        assertEquals(1970, y2); assertEquals(1, m2); assertEquals(1, d2)
    }

    @Test fun `format utc`() {
        assertEquals("03:43 UTC", DaylightCalculator.formatUtc(223))
        assertEquals("00:00 UTC", DaylightCalculator.formatUtc(1440))
    }
}
