package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadinessCalculatorTest {

    @Test
    fun `empty snapshot reports zero ready and names missing essentials`() {
        val report = ReadinessCalculator.calculate(CapabilitySnapshot())
        assertEquals(7, report.rows.size)
        assertEquals(0, report.rows.count { it.status == ReadinessStatus.PASS })
        assertTrue(report.summary.startsWith("0 of 7 ready"))
        assertTrue("summary must name maps: ${report.summary}", report.summary.contains("maps"))
        assertTrue("summary must name model: ${report.summary}", report.summary.contains("model"))
    }

    @Test
    fun `all-pass snapshot reports full readiness without missing suffix`() {
        val snapshot = CapabilitySnapshot(
            modelInstalled = true,
            modelLoadable = true,
            modelVersion = "3",
            knowledgePackPresent = true,
            knowledgePackValid = true,
            knowledgePackVersion = "12",
            mapsPresent = true,
            mapsRegion = "UK South",
            gpsCapable = true,
            gpsDetail = "±20 m",
            storageFreeGb = 12.4,
            batteryPercent = 82,
            lastSelfTestAt = 1_000L
        )
        val report = ReadinessCalculator.calculate(snapshot)
        assertEquals("7 of 7 ready", report.summary)
        assertTrue(report.rows.all { it.status == ReadinessStatus.PASS })
    }

    @Test
    fun `model row fails distinctly for not-installed vs installed-but-unloadable`() {
        val notInstalled = ReadinessCalculator.calculate(CapabilitySnapshot(modelInstalled = false))
            .rows.first { it.resourceKey == "model" }
        assertEquals(ReadinessStatus.FAIL, notInstalled.status)
        assertTrue(notInstalled.detail.contains("Not installed"))

        val unloadable = ReadinessCalculator.calculate(
            CapabilitySnapshot(modelInstalled = true, modelLoadable = false, modelVersion = "3")
        ).rows.first { it.resourceKey == "model" }
        assertEquals(ReadinessStatus.FAIL, unloadable.status)
        assertTrue(unloadable.detail.contains("failed to load"))
    }

    @Test
    fun `storage warns below 2 GB and fails below half a GB`() {
        fun statusFor(free: Double): ReadinessStatus =
            ReadinessCalculator.calculate(CapabilitySnapshot(storageFreeGb = free))
                .rows.first { it.resourceKey == "storage" }.status

        assertEquals(ReadinessStatus.FAIL, statusFor(0.3))
        assertEquals(ReadinessStatus.WARN, statusFor(1.5))
        assertEquals(ReadinessStatus.PASS, statusFor(8.0))
    }

    @Test
    fun `gps unknown remains unknown and is not counted as missing`() {
        val report = ReadinessCalculator.calculate(CapabilitySnapshot(gpsCapable = null))
        val gps = report.rows.first { it.resourceKey == "gps" }
        assertEquals(ReadinessStatus.UNKNOWN, gps.status)
        assertTrue("UNKNOWN must not be listed as missing: ${report.summary}", !report.summary.contains("GPS missing"))
    }
}
