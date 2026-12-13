package com.manicpanic82.survivor.domain.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class CompassHelpersTest {
    @Test fun `normalize wraps negatives and over-360`() {
        assertEquals(350f, CompassHelpers.normalizeHeading(-10f), 0.001f)
        assertEquals(10f, CompassHelpers.normalizeHeading(370f), 0.001f)
        assertEquals(0f, CompassHelpers.normalizeHeading(360f), 0.001f)
    }

    @Test fun `cardinal text from helpers`() {
        assertEquals("North", CompassHelpers.cardinalText(0f))
        assertEquals("East", CompassHelpers.cardinalText(90f))
        assertEquals("South-west", CompassHelpers.cardinalText(225f))
        assertEquals("North", CompassHelpers.cardinalText(359f))
    }

    @Test fun `accuracy mapping from sensor status ints`() {
        assertEquals(CompassAccuracy.UNCALIBRATED, CompassHelpers.accuracyFromSensorStatus(0))
        assertEquals(CompassAccuracy.LOW, CompassHelpers.accuracyFromSensorStatus(1))
        assertEquals(CompassAccuracy.MEDIUM, CompassHelpers.accuracyFromSensorStatus(2))
        assertEquals(CompassAccuracy.HIGH, CompassHelpers.accuracyFromSensorStatus(3))
        assertEquals(CompassAccuracy.UNCALIBRATED, CompassHelpers.accuracyFromSensorStatus(-1))
        assertEquals(CompassAccuracy.UNCALIBRATED, CompassHelpers.accuracyFromSensorStatus(99))
    }

    @Test fun `reading normalizes and labels cardinal`() {
        val r = CompassHelpers.reading(450f, CompassAccuracy.MEDIUM, now = 42L)
        assertEquals(true, r.available)
        assertEquals(90f, r.headingDeg!!, 0.001f)
        assertEquals("East", r.cardinalText)
        assertEquals(42L, r.capturedAt)
    }

    @Test fun `unavailable reading never fakes a heading`() {
        val r = CompassReading.unavailable()
        assertFalse(r.available)
        assertNull(r.headingDeg)
        assertNull(r.cardinalText)
        assertEquals(CompassAccuracy.UNAVAILABLE, r.accuracy)
    }
}
