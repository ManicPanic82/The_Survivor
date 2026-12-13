package com.manicpanic82.survivor.domain.navigation

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** A geographic point (degrees). */
data class GeoPoint(val latitudeDeg: Double, val longitudeDeg: Double)

/** Pure geographic maths (ROADMAP Phase 6): no Android imports, JVM-unit-testable. Angles in degrees unless stated. */
object GeoMath {
    const val EARTH_RADIUS_M: Double = 6_371_000.0

    /** Normalise any heading/bearing to [0, 360). NaN/infinite -> 0.0. */
    fun normalizeHeading(deg: Double): Double {
        if (deg.isNaN() || deg.isInfinite()) return 0.0
        var d = deg % 360.0
        if (d < 0.0) d += 360.0
        return if (d >= 360.0) 0.0 else d
    }

    fun normalizeHeading(deg: Float): Float = normalizeHeading(deg.toDouble()).toFloat()

    /** Longitude difference normalised to [-180, 180) so antimeridian crossings take the shortest way. */
    fun longitudeDeltaDeg(fromLon: Double, toLon: Double): Double {
        var d = (toLon - fromLon + 540.0) % 360.0
        if (d < 0.0) d += 360.0
        return d - 180.0
    }

    fun normalizeLongitudeDeg(lon: Double): Double {
        var d = (lon + 540.0) % 360.0
        if (d < 0.0) d += 360.0
        return d - 180.0
    }

    /** Great-circle (haversine) distance in metres. Antipodal-safe: haversine `a` is clamped to [0,1]. */
    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dPhi = Math.toRadians(lat2 - lat1)
        val dLambda = Math.toRadians(longitudeDeltaDeg(lon1, lon2))
        val sinPhi = sin(dPhi / 2.0)
        val sinLambda = sin(dLambda / 2.0)
        val a = (sinPhi * sinPhi + cos(phi1) * cos(phi2) * sinLambda * sinLambda).coerceIn(0.0, 1.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_M * c
    }

    /** Initial bearing from point 1 to point 2, normalised to [0, 360). Same point -> 0.0 (never NaN). */
    fun initialBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        if (lat1 == lat2 && longitudeDeltaDeg(lon1, lon2) == 0.0) return 0.0
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(longitudeDeltaDeg(lon1, lon2))
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        if (y == 0.0 && x == 0.0) return 0.0 // antipodal: bearing undefined; return 0 rather than NaN
        return normalizeHeading(Math.toDegrees(atan2(y, x)))
    }

    private val CARDINALS = listOf("North", "North-east", "East", "South-east", "South", "South-west", "West", "North-west")

    /** 8-point cardinal text for a heading in degrees. Boundaries at 22.5° offsets (22.5 -> North-east, 22.4 -> North). */
    fun cardinal8(deg: Double): String {
        val n = normalizeHeading(deg)
        val idx = floor((n + 22.5) / 45.0).toInt() % 8
        return CARDINALS[idx]
    }

    fun cardinal8(deg: Float): String = cardinal8(deg.toDouble())

    /** Destination point from start following [bearingDeg] for [distanceM] metres on a sphere. Longitude normalised. */
    fun destinationPoint(latitudeDeg: Double, longitudeDeg: Double, bearingDeg: Double, distanceM: Double): GeoPoint {
        if (distanceM == 0.0 || !distanceM.isFinite()) return GeoPoint(latitudeDeg, normalizeLongitudeDeg(longitudeDeg))
        val delta = distanceM / EARTH_RADIUS_M
        val theta = Math.toRadians(normalizeHeading(bearingDeg))
        val phi1 = Math.toRadians(latitudeDeg)
        val lambda1 = Math.toRadians(longitudeDeg)
        val sinPhi2 = sin(phi1) * cos(delta) + cos(phi1) * sin(delta) * cos(theta)
        val phi2 = kotlin.math.asin(sinPhi2.coerceIn(-1.0, 1.0))
        val y = sin(theta) * sin(delta) * cos(phi1)
        val x = cos(delta) - sin(phi1) * sin(phi2)
        val lambda2 = lambda1 + atan2(y, x)
        return GeoPoint(Math.toDegrees(phi2), normalizeLongitudeDeg(Math.toDegrees(lambda2)))
    }

    /** acos guard used by daylight maths shares this clamping idea; kept internal-friendly. */
    internal fun acosDegClamped(v: Double): Double = Math.toDegrees(acos(v.coerceIn(-1.0, 1.0)))

    @Suppress("unused") private val PI_REF = PI
}
