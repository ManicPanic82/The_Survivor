package com.manicpanic82.survivor.domain.environment

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherProviderTest {
    @Test fun `offline provider is typed unavailable`() = runTest {
        val r = OfflineWeatherProvider().current("UK")
        assertEquals(DomainError.OfflineUnavailable, (r as AppResult.Failure).error)
    }

    @Test fun `cached only with empty store is unavailable`() = runTest {
        val p = CachedOnlyWeatherProvider(InMemoryWeatherCache(null), nowMs = { 10_000L })
        val r = p.current("UK")
        assertEquals(DomainError.OfflineUnavailable, (r as AppResult.Failure).error)
    }

    @Test fun `cached fresh snapshot is not stale and keeps source`() = runTest {
        val stored = CachedWeather("Light rain", 11.0, fetchedAtEpochMs = 9_000L, source = "cached-seed")
        val p = CachedOnlyWeatherProvider(InMemoryWeatherCache(stored), nowMs = { 10_000L }, staleAfterMs = 60_000L)
        val r = p.current("UK") as AppResult.Success
        assertFalse(r.data.isStale)
        assertEquals("cached-seed", r.data.source)
        assertEquals("Light rain", r.data.description)
    }

    @Test fun `cached old snapshot returns stale flag`() = runTest {
        val stored = CachedWeather("Overcast", null, fetchedAtEpochMs = 0L, source = "cached-seed")
        val p = CachedOnlyWeatherProvider(InMemoryWeatherCache(stored), nowMs = { 10_000_000L }, staleAfterMs = 60_000L)
        val r = p.current("UK") as AppResult.Success
        assertTrue(r.data.isStale)
    }

    @Test fun `environment builder labels missing location and missing weather honestly`() {
        val ctx = EnvironmentContextBuilder.build(
            nowEpochMs = 0L, fix = null, power = null, connectivity = null, daylight = null, weather = null,
        )
        assertTrue(ctx.daylightLabel.contains("Location needed"))
        assertTrue(ctx.weatherLabel.contains("never shows cached as live"))
    }
}
