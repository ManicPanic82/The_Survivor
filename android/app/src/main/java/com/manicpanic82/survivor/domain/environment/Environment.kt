package com.manicpanic82.survivor.domain.environment

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.ConnectivityState
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.LocationFix
import com.manicpanic82.survivor.domain.PowerSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/** Result of a daylight calculation for one (lat, lon, date). Times are UTC minutes-of-day [0,1440). */
sealed class DaylightResult {
    data class Normal(val sunriseUtcMinutes: Int, val sunsetUtcMinutes: Int, val daylightMinutes: Int) : DaylightResult()
    object PolarDay : DaylightResult()
    object PolarNight : DaylightResult()
}

/**
 * Pure sunrise/sunset approximation (Almanac-for-Computers / NOAA simplified solar algorithm,
 * refraction correction 90.833°). UTC output; longitude converts local solar time to UTC.
 * No timezone parameter is needed because output is UTC minutes-of-day.
 */
object DaylightCalculator {

    fun calculate(latitudeDeg: Double, longitudeDeg: Double, epochDay: Long): DaylightResult {
        val (year, month, day) = civilFromDays(epochDay)
        val n = dayOfYear(year, month, day)
        // Apparatus from the standard worksheet (Ed Williams' sunrise/sunset algorithm):
        // lngHour = lon/15; rise t = N + (6-lngHour)/24; set t = N + (18-lngHour)/24.
        val lngHour = longitudeDeg / 15.0
        val rise = sunTime(latitudeDeg, n + (6.0 - lngHour) / 24.0, isSunrise = true, lngHour)
            ?: return if (sunNeverRises(latitudeDeg, n)) DaylightResult.PolarNight else DaylightResult.PolarDay
        val set = sunTime(latitudeDeg, n + (18.0 - lngHour) / 24.0, isSunrise = false, lngHour)
            ?: return if (sunNeverRises(latitudeDeg, n)) DaylightResult.PolarNight else DaylightResult.PolarDay
        val sunriseMin = normMinutes(rise)
        val sunsetMin = normMinutes(set)
        var daylight = sunsetMin - sunriseMin
        if (daylight < 0) daylight += 24 * 60
        return DaylightResult.Normal(sunriseMin, sunsetMin, daylight.coerceIn(0, 24 * 60))
    }

    /** True when [nowEpochMs] falls between sunrise and sunset UTC for its date at (lat,lon). PolarDay -> true, PolarNight -> false. */
    fun isDaylight(nowEpochMs: Long, latitudeDeg: Double, longitudeDeg: Double): Boolean {
        val epochDay = floor(nowEpochMs / 86_400_000.0).toLong()
        val minuteOfDayUtc = ((nowEpochMs / 60_000L) - epochDay * 1440L).toInt().coerceIn(0, 1439)
        return when (val r = calculate(latitudeDeg, longitudeDeg, epochDay)) {
            is DaylightResult.Normal -> minuteOfDayUtc in r.sunriseUtcMinutes until r.sunsetUtcMinutes ||
                (r.sunsetUtcMinutes < r.sunriseUtcMinutes && (minuteOfDayUtc >= r.sunriseUtcMinutes || minuteOfDayUtc < r.sunsetUtcMinutes))
            DaylightResult.PolarDay -> true
            DaylightResult.PolarNight -> false
        }
    }

    /** Human UTC time for minutes-of-day, e.g. 223 -> "03:43 UTC". */
    fun formatUtc(minutesOfDay: Int): String {
        val m = ((minutesOfDay % 1440) + 1440) % 1440
        return "%02d:%02d UTC".format(m / 60, m % 60)
    }

    // --- internals ---

    /** Returns UT (hours, may need normalising) or null when cosH is out of range (polar case). */
    private fun sunTime(latDeg: Double, tDays: Double, isSunrise: Boolean, lngHour: Double): Double? {
        // Mean anomaly
        val m = (0.9856 * tDays) - 3.289
        // True longitude
        var l = m + (1.916 * sin(Math.toRadians(m))) + (0.020 * sin(Math.toRadians(2 * m))) + 282.634
        l = norm360(l)
        // Right ascension
        var ra = Math.toDegrees(kotlin.math.atan(0.91764 * tan(Math.toRadians(l))))
        ra = norm360(ra)
        // Adjust RA into the same quadrant as L
        val lQuad = floor(l / 90.0) * 90.0
        val raQuad = floor(ra / 90.0) * 90.0
        ra += (lQuad - raQuad)
        // Declination
        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(kotlin.math.asin(sinDec.coerceIn(-1.0, 1.0)))
        // cos(zenith 90.833°)
        val cosZ = cos(Math.toRadians(90.833))
        val cosH = (cosZ - sinDec * sin(Math.toRadians(latDeg))) / (cosDec * cos(Math.toRadians(latDeg)))
        if (cosH > 1.0 || cosH < -1.0) return null
        val hDeg = if (isSunrise) 360.0 - Math.toDegrees(kotlin.math.acos(cosH.coerceIn(-1.0, 1.0)))
        else Math.toDegrees(kotlin.math.acos(cosH.coerceIn(-1.0, 1.0)))
        val tHours = (hDeg / 15.0) + (ra / 15.0) - (0.06571 * tDays) - 6.622
        return tHours - lngHour // UT hours
    }

    private fun sunNeverRises(latDeg: Double, n: Int): Boolean {
        // Re-evaluate sign at equinox-ish declination by sampling the worksheet declination for day N:
        // if cosH > 1 the sun never rises (polar night); sampling via calculate() helper fields:
        val lngHour = 0.0
        val tDays = n + (6.0 - lngHour) / 24.0
        val m = (0.9856 * tDays) - 3.289
        var l = m + (1.916 * sin(Math.toRadians(m))) + (0.020 * sin(Math.toRadians(2 * m))) + 282.634
        l = norm360(l)
        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(kotlin.math.asin(sinDec.coerceIn(-1.0, 1.0)))
        val cosZ = cos(Math.toRadians(90.833))
        val cosH = (cosZ - sinDec * sin(Math.toRadians(latDeg))) / (cosDec * cos(Math.toRadians(latDeg)))
        return cosH > 1.0
    }

    private fun normMinutes(hours: Double): Int {
        var m = (hours * 60.0).roundToIntCompat()
        m %= 1440
        if (m < 0) m += 1440
        return m
    }

    private fun norm360(v: Double): Double {
        var x = v % 360.0
        if (x < 0.0) x += 360.0
        return x
    }

    private fun Double.roundToIntCompat(): Int = floor(this + 0.5).toInt()

    /** Days-from-civil inverse (Howard Hinnant's civil_from_days), epochDay 0 = 1970-01-01. */
    internal fun civilFromDays(epochDay: Long): Triple<Int, Int, Int> {
        val z = epochDay + 719_468L
        val era = if (z >= 0) z / 146_097L else (z - 146_096L) / 146_097L
        val doe = z - era * 146_097L              // [0, 146096]
        val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100) // [0, 365]
        val mp = (5 * doy + 2) / 153              // [0, 11]
        val d = doy - (153 * mp + 2) / 5 + 1      // [1, 31]
        val m = if (mp < 10) mp + 3 else mp - 9   // [1, 12]
        val year = if (m <= 2) y + 1 else y
        return Triple(year.toInt(), m.toInt(), d.toInt())
    }

    internal fun dayOfYear(year: Int, month: Int, day: Int): Int {
        val leap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
        val daysBefore = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val base = daysBefore[month - 1] + day
        return if (leap && month > 2) base + 1 else base
    }

    @Suppress("unused") private val PI_REF = PI
}

/** Cached weather snapshot. [isStale] is computed by the provider against its freshness threshold — never presented as live. */
data class CachedWeather(
    val description: String,
    val temperatureC: Double? = null,
    val fetchedAtEpochMs: Long,
    val source: String,
    val isStale: Boolean = false,
)

/** Persistence seam for the cached snapshot (DataStore in production, in-memory in tests). */
interface WeatherCacheStore {
    suspend fun load(): CachedWeather?
    suspend fun save(weather: CachedWeather)
}

class InMemoryWeatherCache(initial: CachedWeather? = null) : WeatherCacheStore {
    private var stored: CachedWeather? = initial
    override suspend fun load(): CachedWeather? = stored
    override suspend fun save(weather: CachedWeather) { stored = weather }
}

/** Weather port (ROADMAP Phase 12). Implementations must never claim live data offline. */
interface WeatherProvider {
    suspend fun current(region: String): AppResult<CachedWeather>
}

/** Always honestly unavailable — no writer, no network in this stage. */
class OfflineWeatherProvider : WeatherProvider {
    override suspend fun current(region: String): AppResult<CachedWeather> =
        AppResult.Failure(DomainError.OfflineUnavailable)
}

/**
 * Cached-only provider: returns the stored snapshot (flagged stale past [staleAfterMs]) or a typed
 * OfflineUnavailable failure when nothing is stored. There is no writer/network this stage, so in
 * production this normally reports unavailable/stale, never live.
 */
class CachedOnlyWeatherProvider(
    private val store: WeatherCacheStore,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val staleAfterMs: Long = DEFAULT_STALE_AFTER_MS,
) : WeatherProvider {
    override suspend fun current(region: String): AppResult<CachedWeather> {
        val stored = store.load() ?: return AppResult.Failure(DomainError.OfflineUnavailable)
        val stale = (nowMs() - stored.fetchedAtEpochMs) > staleAfterMs
        return AppResult.Success(stored.copy(isStale = stale))
    }

    companion object { const val DEFAULT_STALE_AFTER_MS: Long = 3L * 60L * 60L * 1000L }
}

/** Assembled environmental context with explicit freshness labels (pure builder, ROADMAP Phase 12). */
data class EnvironmentContext(
    val nowEpochMs: Long,
    val fix: LocationFix?,
    val power: PowerSnapshot?,
    val connectivity: ConnectivityState?,
    val daylight: DaylightResult?,
    val daylightLabel: String,
    val weather: CachedWeather?,
    val weatherLabel: String,
)

object EnvironmentContextBuilder {
    fun build(
        nowEpochMs: Long,
        fix: LocationFix?,
        power: PowerSnapshot?,
        connectivity: ConnectivityState?,
        daylight: DaylightResult?,
        weather: CachedWeather?,
    ): EnvironmentContext {
        val daylightLabel = when (daylight) {
            null -> "Location needed for daylight calc"
            is DaylightResult.Normal -> "Daylight (calculated): sunrise ${DaylightCalculator.formatUtc(daylight.sunriseUtcMinutes)}" +
                " sunset ${DaylightCalculator.formatUtc(daylight.sunsetUtcMinutes)} · " +
                "${daylight.daylightMinutes / 60}h ${daylight.daylightMinutes % 60}m of daylight (calculated locally, UTC)"
            DaylightResult.PolarDay -> "Polar day (calculated): the sun does not set today at this latitude"
            DaylightResult.PolarNight -> "Polar night (calculated): the sun does not rise today at this latitude"
        }
        val weatherLabel = when {
            weather == null -> "No live weather — offline mode never shows cached as live"
            weather.isStale -> "Cached weather (stale, fetched at ${weather.fetchedAtEpochMs} via ${weather.source}): ${weather.description} — not live"
            else -> "Cached weather (fetched at ${weather.fetchedAtEpochMs} via ${weather.source}): ${weather.description} — not live"
        }
        return EnvironmentContext(nowEpochMs, fix, power, connectivity, daylight, daylightLabel, weather, weatherLabel)
    }
}
