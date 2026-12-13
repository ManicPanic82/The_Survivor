package com.manicpanic82.survivor.domain.navigation

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.LocationFix
import com.manicpanic82.survivor.domain.LocationQuality
import com.manicpanic82.survivor.domain.StoredWaypoint
import com.manicpanic82.survivor.domain.WaypointSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BearingOnlyRoutingTest {
    private fun fix() = LocationFix(0.0, 0.0, 15f, 1_000L, "gps", false, LocationQuality.GOOD, 1_000L)
    private fun wp(lat: Double? = 0.0, lon: Double? = 1.0) =
        StoredWaypoint("w1", "East point", 0L, 0L, lat, lon, source = WaypointSource.GPS)

    @Test fun `no map pack and no explicit bearing fallback refuses with OfflineUnavailable`() = runTest {
        val engine = BearingOnlyRoutingEngine(NoMapDataProvider())
        val r = engine.route(RouteRequest(fromFix = fix(), toWaypoint = wp(), allowBearingFallback = false))
        assertTrue(r is AppResult.Failure)
        assertEquals(DomainError.OfflineUnavailable, (r as AppResult.Failure).error)
    }

    @Test fun `explicit bearing fallback with coords gives straight-line labelled plan`() = runTest {
        val engine = BearingOnlyRoutingEngine(NoMapDataProvider())
        val r = engine.route(RouteRequest(fromFix = fix(), toWaypoint = wp(), allowBearingFallback = true))
        assertTrue(r is AppResult.Success)
        val plan = (r as AppResult.Success).data
        assertEquals(RouteKind.BearingOnly, plan.kind)
        assertTrue(plan.straightLine)
        assertEquals("Straight-line bearing — not a route", plan.label)
        assertEquals(90.0, plan.bearingDeg!!, 0.01)
        assertEquals(111195.0, plan.distanceM, 5.0)
        assertTrue(plan.coverageWarnings.isNotEmpty())
    }

    @Test fun `missing waypoint coords is a typed failure, never invented`() = runTest {
        val engine = BearingOnlyRoutingEngine(NoMapDataProvider())
        val r = engine.route(RouteRequest(fromFix = fix(), toWaypoint = wp(lat = null, lon = null), allowBearingFallback = true))
        assertTrue(r is AppResult.Failure)
        assertEquals(DomainError.ValidationDenied, (r as AppResult.Failure).error)
    }

    @Test fun `missing fix is a typed failure`() = runTest {
        val engine = BearingOnlyRoutingEngine(NoMapDataProvider())
        val r = engine.route(RouteRequest(fromFix = null, toWaypoint = wp(), allowBearingFallback = true))
        assertTrue(r is AppResult.Failure)
        assertEquals(DomainError.ValidationDenied, (r as AppResult.Failure).error)
    }

    @Test fun `no map provider reports not installed and prepare refuses region`() = runTest {
        val p = NoMapDataProvider()
        val state = p.regionState(RegionId("UK-SE")) as AppResult.Success
        assertTrue(state.data is MapCoverageState.NotInstalled)
        val prep = p.prepare(RegionId("UK-SE"))
        assertEquals(DomainError.RegionNotInstalled, (prep as AppResult.Failure).error)
    }

    @Test fun `corrupt map pack fails corrupt not offline`() = runTest {
        val corrupt = object : MapDataProvider {
            override suspend fun regionState(region: RegionId) =
                AppResult.Success(MapCoverageState.Corrupt(region, "checksum mismatch")) as AppResult<MapCoverageState>
            override suspend fun prepare(region: RegionId): AppResult<Unit> = AppResult.Success(Unit)
        }
        val engine = BearingOnlyRoutingEngine(corrupt)
        val r = engine.route(RouteRequest(fromFix = fix(), toWaypoint = wp(), region = RegionId("UK"), allowBearingFallback = true))
        assertEquals(DomainError.CorruptResource, (r as AppResult.Failure).error)
    }
}
