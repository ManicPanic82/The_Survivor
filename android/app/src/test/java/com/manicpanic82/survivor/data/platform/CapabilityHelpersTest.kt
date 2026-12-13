package com.manicpanic82.survivor.data.platform

import org.junit.Assert.assertEquals
import org.junit.Test

class CapabilityHelpersTest {
    @Test fun `battery percent`() {
        assertEquals(50, batteryPercent(50, 100)); assertEquals(100, batteryPercent(100, 100))
        assertEquals(0, batteryPercent(0, 100))
        assertEquals(null, batteryPercent(-1, 100)); assertEquals(null, batteryPercent(1, 0))
    }
    @Test fun `storage formatting`() {
        assertEquals("1.0 GB free", formatStorage(1024L * 1024 * 1024))
        assertEquals("1.5 GB free", formatStorage((1.5 * 1024 * 1024 * 1024).toLong()))
    }
}
