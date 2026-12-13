package com.manicpanic82.survivor.domain.navigation

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.LocationFix
import com.manicpanic82.survivor.domain.StoredWaypoint
import kotlinx.coroutines.flow.Flow

/** Region identifier for a downloadable map pack (plan §2 frozen contracts, ROADMAP Phase 6). */
data class RegionId(val value: String) {
    init { require(value.isNotBlank()) { "RegionId must not be blank" } }
}

/** Honest map-coverage state. Installed data always carries version + freshness; absence/corruption are explicit. */
sealed class MapCoverageState {
    abstract val region: RegionId
    data class Installed(override val region: RegionId, val version: String, val freshnessLabel: String? = null) : MapCoverageState()
    data class NotInstalled(override val region: RegionId) : MapCoverageState()
    data class Corrupt(override val region: RegionId, val detail: String? = null) : MapCoverageState()
}

/** Separate ports (ADR-0005): map data != routing. `prepare` is local-only readiness, never a network fetch. */
interface MapDataProvider {
    suspend fun regionState(region: RegionId): AppResult<MapCoverageState>
    suspend fun prepare(region: RegionId): AppResult<Unit>
}

interface RoutingEngine {
    suspend fun route(request: RouteRequest): AppResult<RoutePlan>
}

/**
 * Routing request. [fromFix] reuses the stage-2 [LocationFix] (lat/lon/accuracy/age/provider).
 * [allowBearingFallback] must be set explicitly by the caller before any straight-line result is produced.
 */
data class RouteRequest(
    val fromFix: LocationFix?,
    val toWaypoint: StoredWaypoint,
    val region: RegionId? = null,
    val allowBearingFallback: Boolean = false,
)

enum class RouteKind { BearingOnly }

/**
 * A route plan. In this stage the only kind is [RouteKind.BearingOnly]: NEVER a fabricated drivable
 * route. `straightLine` is always true and `label` is the exact honest warning shown to the user.
 */
data class RoutePlan(
    val kind: RouteKind,
    val bearingDeg: Double?,
    val distanceM: Double,
    val straightLine: Boolean = true,
    val label: String = LABEL,
    val source: String,
    val coverageWarnings: List<String> = emptyList(),
) {
    companion object { const val LABEL = "Straight-line bearing — not a route" }
}

/** Production map provider until spike S2 selects one: nothing is installed, nothing is pretended. */
class NoMapDataProvider : MapDataProvider {
    override suspend fun regionState(region: RegionId): AppResult<MapCoverageState> =
        AppResult.Success(MapCoverageState.NotInstalled(region))

    override suspend fun prepare(region: RegionId): AppResult<Unit> =
        AppResult.Failure(DomainError.RegionNotInstalled)
}

/**
 * Bearing-only routing (ROADMAP Phase 6 fallback). Behaviour:
 *  - No map pack installed (production config) and caller did NOT explicitly request bearing fallback
 *    -> Failure(OfflineUnavailable). A drivable route is never fabricated.
 *  - Explicit fallback + fix coords + waypoint coords -> straight-line bearing/distance via [GeoMath] only.
 *  - Explicit fallback but coordinates missing -> Failure(ValidationDenied) (typed, no invented bearing).
 *  - Corrupt map pack -> Failure(CorruptResource).
 */
class BearingOnlyRoutingEngine(
    private val mapDataProvider: MapDataProvider = NoMapDataProvider(),
) : RoutingEngine {

    override suspend fun route(request: RouteRequest): AppResult<RoutePlan> {
        val warnings = mutableListOf<String>()
        if (request.region != null) {
            when (val state = (mapDataProvider.regionState(request.region) as? AppResult.Success)?.data) {
                is MapCoverageState.Corrupt -> return AppResult.Failure(DomainError.CorruptResource)
                is MapCoverageState.Installed -> warnings +=
                    "Map pack ${state.region.value} v${state.version} present, but no routing provider is selected yet (spike S2 deferred) — bearing only."
                is MapCoverageState.NotInstalled -> warnings +=
                    "No map pack installed for ${state.region.value} — bearing only, no route."
                null -> warnings += "Map coverage unknown — bearing only, no route."
            }
        } else {
            warnings += "No map pack installed — bearing only, no route."
        }

        if (!request.allowBearingFallback) return AppResult.Failure(DomainError.OfflineUnavailable)

        val fix = request.fromFix ?: return AppResult.Failure(DomainError.ValidationDenied)
        val lat = request.toWaypoint.latitude ?: return AppResult.Failure(DomainError.ValidationDenied)
        val lon = request.toWaypoint.longitude ?: return AppResult.Failure(DomainError.ValidationDenied)

        val bearing = GeoMath.initialBearingDeg(fix.latitude, fix.longitude, lat, lon)
        val distance = GeoMath.haversineMeters(fix.latitude, fix.longitude, lat, lon)
        return AppResult.Success(
            RoutePlan(
                kind = RouteKind.BearingOnly,
                bearingDeg = bearing,
                distanceM = distance,
                straightLine = true,
                label = RoutePlan.LABEL,
                source = "bearing-only (GeoMath) from GPS fix",
                coverageWarnings = warnings.toList(),
            )
        )
    }
}

/** Compass accuracy levels (mirrors SensorManager accuracy, plus honest unavailable/uncalibrated). */
enum class CompassAccuracy { UNCALIBRATED, LOW, MEDIUM, HIGH, UNAVAILABLE }

/** One compass reading. [headingDeg] is null whenever [available] is false — a heading is never faked. */
data class CompassReading(
    val headingDeg: Float?,
    val cardinalText: String?,
    val accuracy: CompassAccuracy,
    val available: Boolean,
    val message: String? = null,
    val capturedAt: Long = 0L,
) {
    companion object {
        fun unavailable(message: String = "Compass unavailable on this device", now: Long = 0L) = CompassReading(
            headingDeg = null, cardinalText = null, accuracy = CompassAccuracy.UNAVAILABLE,
            available = false, message = message, capturedAt = now,
        )
    }
}

interface CompassProvider {
    val readings: Flow<CompassReading>
}

/** Pure compass helpers (heading normalisation + cardinal + sensor-accuracy mapping), unit-tested. */
object CompassHelpers {
    fun normalizeHeading(deg: Float): Float = GeoMath.normalizeHeading(deg)
    fun normalizeHeading(deg: Double): Double = GeoMath.normalizeHeading(deg)
    fun cardinalText(deg: Float): String = GeoMath.cardinal8(deg)

    /** SensorEvent/Sensor accuracy ints: UNRELIABLE(0), LOW(1), MEDIUM(2), HIGH(3); anything else -> UNCALIBRATED. */
    fun accuracyFromSensorStatus(status: Int): CompassAccuracy = when (status) {
        0 -> CompassAccuracy.UNCALIBRATED
        1 -> CompassAccuracy.LOW
        2 -> CompassAccuracy.MEDIUM
        3 -> CompassAccuracy.HIGH
        else -> CompassAccuracy.UNCALIBRATED
    }

    fun reading(headingDeg: Float, accuracy: CompassAccuracy, now: Long = 0L): CompassReading {
        val n = GeoMath.normalizeHeading(headingDeg)
        return CompassReading(
            headingDeg = n, cardinalText = GeoMath.cardinal8(n.toDouble()), accuracy = accuracy,
            available = true, capturedAt = now,
        )
    }
}
