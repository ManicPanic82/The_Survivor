package com.manicpanic82.survivor.domain.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {
    @Test fun `equator one degree longitude distance`() {
        // 1 degree at equator with R=6371000 m is ~111195 m.
        val d = GeoMath.haversineMeters(0.0, 0.0, 0.0, 1.0)
        assertEquals(111195.0, d, 5.0)
    }

    @Test fun `bearing due north east south west`() {
        assertEquals(0.0, GeoMath.initialBearingDeg(0.0, 0.0, 1.0, 0.0), 0.001)
        assertEquals(90.0, GeoMath.initialBearingDeg(0.0, 0.0, 0.0, 1.0), 0.001)
        assertEquals(180.0, GeoMath.initialBearingDeg(0.0, 0.0, -1.0, 0.0), 0.001)
        assertEquals(270.0, GeoMath.initialBearingDeg(0.0, 0.0, 0.0, -1.0), 0.001)
    }

    @Test fun `antimeridian takes shortest way east`() {
        // From lon 179.9 to -179.9 is +0.2° eastward, not -359.8°.
        val b = GeoMath.initialBearingDeg(0.0, 179.9, 0.0, -179.9)
        assertEquals(90.0, b, 0.5)
        val d = GeoMath.haversineMeters(0.0, 179.9, 0.0, -179.9)
        assertEquals(22239.0, d, 10.0) // 0.2° at equator
        assertTrue(d < 100_000.0)
    }

    @Test fun `antipodal-ish points do not produce NaN`() {
        val d = GeoMath.haversineMeters(0.0, 0.0, 0.0, 180.0)
        val b = GeoMath.initialBearingDeg(0.0, 0.0, 0.0, 180.0)
        assertTrue("distance finite", d.isFinite())
        assertTrue("bearing finite", b.isFinite())
        assertEquals(Math.PI * GeoMath.EARTH_RADIUS_M, d, 2.0)
        val near = GeoMath.haversineMeters(89.0, 0.0, -89.0, 180.0)
        assertTrue(near.isFinite())
    }

    @Test fun `same point bearing and distance`() {
        assertEquals(0.0, GeoMath.initialBearingDeg(51.5, -0.12, 51.5, -0.12), 0.0)
        assertEquals(0.0, GeoMath.haversineMeters(51.5, -0.12, 51.5, -0.12), 0.0)
    }

    @Test fun `cardinal eight boundaries`() {
        assertEquals("North", GeoMath.cardinal8(0.0))
        assertEquals("North", GeoMath.cardinal8(22.4))
        assertEquals("North-east", GeoMath.cardinal8(22.5))
        assertEquals("North-east", GeoMath.cardinal8(67.4))
        assertEquals("East", GeoMath.cardinal8(67.5))
        assertEquals("East", GeoMath.cardinal8(90.0))
        assertEquals("South-east", GeoMath.cardinal8(135.0))
        assertEquals("South", GeoMath.cardinal8(180.0))
        assertEquals("South-west", GeoMath.cardinal8(225.0))
        assertEquals("West", GeoMath.cardinal8(270.0))
        assertEquals("North-west", GeoMath.cardinal8(315.0))
        assertEquals("North-west", GeoMath.cardinal8(337.4))
        assertEquals("North", GeoMath.cardinal8(337.5))
        assertEquals("North", GeoMath.cardinal8(360.0))
        assertEquals("North", GeoMath.cardinal8(-10.0))
        assertEquals("West", GeoMath.cardinal8(-90.0))
    }

    @Test fun `normalize heading wraps`() {
        assertEquals(10.0, GeoMath.normalizeHeading(370.0), 0.0001)
        assertEquals(350.0, GeoMath.normalizeHeading(-10.0), 0.0001)
        assertEquals(0.0, GeoMath.normalizeHeading(720.0), 0.0001)
        assertEquals(0.0, GeoMath.normalizeHeading(Double.NaN), 0.0)
    }

    @Test fun `destination point round trip`() {
        val dest = GeoMath.destinationPoint(0.0, 0.0, 90.0, 111195.0)
        assertEquals(0.0, dest.latitudeDeg, 0.01)
        assertEquals(1.0, dest.longitudeDeg, 0.01)
        val back = GeoMath.initialBearingDeg(0.0, 0.0, dest.latitudeDeg, dest.longitudeDeg)
        assertEquals(90.0, back, 0.1)
        val north = GeoMath.destinationPoint(0.0, 0.0, 0.0, 111195.0)
        assertEquals(1.0, north.latitudeDeg, 0.01)
        assertEquals(0.0, north.longitudeDeg, 0.01)
    }

    @Test fun `destination across antimeridian normalizes longitude`() {
        val dest = GeoMath.destinationPoint(0.0, 179.9, 90.0, 22239.0)
        assertEquals(-179.9, dest.longitudeDeg, 0.01)
    }

    @Test fun `longitude delta shortest`() {
        assertEquals(20.0, GeoMath.longitudeDeltaDeg(170.0, -170.0), 0.0001)
        assertEquals(-20.0, GeoMath.longitudeDeltaDeg(-170.0, 170.0), 0.0001)
        assertEquals(1.0, GeoMath.longitudeDeltaDeg(0.0, 1.0), 0.0001)
    }
}
