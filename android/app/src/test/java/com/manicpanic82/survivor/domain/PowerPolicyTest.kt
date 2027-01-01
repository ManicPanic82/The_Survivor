package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerPolicyTest {
    @Test fun `normal at and above conserve threshold`() {
        assertEquals(PowerLevel.NORMAL, PowerPolicy.evaluate(100).profile)
        assertEquals(PowerLevel.NORMAL, PowerPolicy.evaluate(30).profile) // boundary: <30 conserves, 30 is normal
        assertEquals(PowerLevel.NORMAL, PowerPolicy.evaluate(50, powerSaveMode = false).profile)
    }

    @Test fun `conserve below 30 percent`() {
        assertEquals(PowerLevel.CONSERVE, PowerPolicy.evaluate(29).profile)
        assertEquals(PowerLevel.CONSERVE, PowerPolicy.evaluate(20).profile) // boundary: 20 is conserve, <20 critical
    }

    @Test fun `critical below 20 percent`() {
        assertEquals(PowerLevel.CRITICAL, PowerPolicy.evaluate(19).profile)
        assertEquals(PowerLevel.CRITICAL, PowerPolicy.evaluate(0).profile)
    }

    @Test fun `saver alone conserves, saver plus moderate thermal is critical`() {
        assertEquals(PowerLevel.CONSERVE, PowerPolicy.evaluate(80, powerSaveMode = true).profile)
        assertEquals(
            PowerLevel.CRITICAL,
            PowerPolicy.evaluate(80, powerSaveMode = true, thermalStatus = ThermalStatus.MODERATE).profile,
        )
        assertEquals(
            PowerLevel.NORMAL,
            PowerPolicy.evaluate(80, powerSaveMode = false, thermalStatus = ThermalStatus.MODERATE).profile,
        )
    }

    @Test fun `unknown level does not invent a profile except via saver`() {
        assertEquals(PowerLevel.NORMAL, PowerPolicy.evaluate(null).profile)
        assertEquals(PowerLevel.CONSERVE, PowerPolicy.evaluate(null, powerSaveMode = true).profile)
    }

    @Test fun `actions mapping sheds only when conserve or critical`() {
        val normal = PowerPolicy.actionsFor(PowerLevel.NORMAL)
        assertFalse(normal.deferSync); assertFalse(normal.deferPacks)
        assertFalse(normal.shedModelEnhancement); assertFalse(normal.reduceMapRefresh)
        for (level in listOf(PowerLevel.CONSERVE, PowerLevel.CRITICAL)) {
            val a = PowerPolicy.actionsFor(level)
            assertTrue(a.deferSync); assertTrue(a.deferPacks)
            assertTrue(a.shedModelEnhancement); assertTrue(a.reduceMapRefresh)
            assertTrue(PowerPolicy.shedDescriptions(level).isNotEmpty())
        }
        assertTrue(PowerPolicy.shedDescriptions(PowerLevel.NORMAL).isEmpty())
    }

    @Test fun `thermal constant mapping`() {
        assertEquals(ThermalStatus.NONE, PowerPolicy.thermalStatusFromPlatformConstant(0))
        assertEquals(ThermalStatus.LIGHT, PowerPolicy.thermalStatusFromPlatformConstant(1))
        assertEquals(ThermalStatus.MODERATE, PowerPolicy.thermalStatusFromPlatformConstant(2))
        assertEquals(ThermalStatus.SEVERE, PowerPolicy.thermalStatusFromPlatformConstant(3))
        assertEquals(ThermalStatus.CRITICAL, PowerPolicy.thermalStatusFromPlatformConstant(4))
        assertEquals(ThermalStatus.EMERGENCY, PowerPolicy.thermalStatusFromPlatformConstant(5))
        assertEquals(ThermalStatus.UNKNOWN, PowerPolicy.thermalStatusFromPlatformConstant(-1))
    }

    @Test fun `moderate and above count as hot`() {
        assertFalse(PowerPolicy.isThermalHot(ThermalStatus.UNKNOWN))
        assertFalse(PowerPolicy.isThermalHot(ThermalStatus.NONE))
        assertFalse(PowerPolicy.isThermalHot(ThermalStatus.LIGHT))
        for (hot in listOf(ThermalStatus.MODERATE, ThermalStatus.SEVERE, ThermalStatus.CRITICAL, ThermalStatus.EMERGENCY)) {
            assertTrue(PowerPolicy.isThermalHot(hot))
        }
    }

    @Test fun `snapshot clamps level and records inputs`() {
        val s = PowerPolicy.evaluate(150, charging = true, thermalStatus = ThermalStatus.LIGHT, updatedAt = 7L)
        assertEquals(100, s.levelPercent)
        assertTrue(s.charging)
        assertEquals(7L, s.updatedAt)
    }
}
