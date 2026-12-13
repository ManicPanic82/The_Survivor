package com.manicpanic82.survivor.data.platform

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.LocationFix
import com.manicpanic82.survivor.domain.LocationProviderPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Platform LocationManager only — NO Play services. Permission is requested by UI; this only reads. */
class LocationProviderImpl(context: Context) : LocationProviderPort {
    private val appContext = context.applicationContext
    private val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val _fixes = MutableSharedFlow<LocationFix>(extraBufferCapacity = 1)
    override val fixes: Flow<LocationFix> = _fixes

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun providerEnabled(): Boolean =
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

    private fun Location.toFix(maxAgeMs: Long, now: Long = System.currentTimeMillis()): LocationFix {
        val age = (now - time).coerceAtLeast(0L)
        val mock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) isMock else isFromMockProvider
        return LocationFix(
            latitude = latitude, longitude = longitude, accuracyM = accuracy,
            ageMs = age, provider = provider ?: "unknown", isMock = mock,
            quality = LocationFix.qualityFor(accuracy, age, maxAgeMs), capturedAt = time,
        )
    }

    @SuppressLint("MissingPermission")
    override suspend fun lastFix(maxAgeMs: Long): AppResult<LocationFix> = withContext(Dispatchers.IO) {
        if (!hasPermission() || !providerEnabled()) return@withContext AppResult.Failure(DomainError.PermissionDenied)
        val candidates = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .sortedBy { it.time }
        val last = candidates.lastOrNull() ?: return@withContext AppResult.Failure(DomainError.DegradedAccuracy)
        val fix = last.toFix(maxAgeMs)
        _fixes.tryEmit(fix)
        AppResult.Success(fix)
    }

    @SuppressLint("MissingPermission")
    override suspend fun freshFix(timeoutMs: Long): AppResult<LocationFix> {
        if (!hasPermission() || !providerEnabled()) return AppResult.Failure(DomainError.PermissionDenied)
        val latch = CountDownLatch(1)
        var received: Location? = null
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) { received = location; latch.countDown() }
            override fun onProviderDisabled(provider: String) {}
            override fun onProviderEnabled(provider: String) {}
            @Deprecated("deprecated") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        val result = withContext(Dispatchers.IO) {
            try {
                val provider = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                val ok = latch.await(timeoutMs, TimeUnit.MILLISECONDS)
                if (ok && received != null) {
                    val fix = received!!.toFix(timeoutMs)
                    _fixes.tryEmit(fix)
                    AppResult.Success(fix)
                } else {
                    // Fall back to last-known honestly (may be DEGRADED/POOR quality).
                    lastFix(timeoutMs)
                }
            } catch (e: SecurityException) { AppResult.Failure(DomainError.PermissionDenied) }
              catch (e: Exception) { AppResult.Failure(DomainError.DegradedAccuracy) }
        }
        runCatching { lm.removeUpdates(listener) }
        return result
    }
}
