package com.manicpanic82.survivor.data.platform

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.LocationManager
import android.os.BatteryManager
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.manicpanic82.survivor.domain.CapabilityServicePort
import com.manicpanic82.survivor.domain.CapabilitySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun batteryPercent(level: Int, scale: Int): Int? {
    if (level < 0 || scale <= 0) return null
    return ((level.toFloat() / scale.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

internal fun formatGb(bytes: Long): Double = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
internal fun formatStorage(bytes: Long): String = "%.1f GB free".format(formatGb(bytes))

class CapabilityServiceImpl(
    context: Context,
    private val hasActiveKnowledgePack: () -> Boolean = { false },
    private val knowledgePackVersionProvider: () -> String? = { null },
) : CapabilityServicePort {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _snapshot = MutableStateFlow(snapshotNow())
    override val snapshot: StateFlow<CapabilitySnapshot> = _snapshot.asStateFlow()

    override fun refreshNow() { scope.launch { _snapshot.value = snapshotNow() } }

    /**
     * Awaitable refresh for callers that read [snapshot] immediately afterwards (startup pack
     * install, self-test). [refreshNow] is fire-and-forget, so reading the flow right after it
     * returns the previous (possibly seed-only) value.
     */
    suspend fun refresh(): CapabilitySnapshot {
        val fresh = withContext(Dispatchers.IO) { snapshotNow() }
        _snapshot.value = fresh
        return fresh
    }

    private fun snapshotNow(): CapabilitySnapshot {
        val now = System.currentTimeMillis()
        val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val pct = batteryPercent(level, scale)
        // Note: charging state is read for completeness; snapshot field is percent only (stage 2).
        val freeBytes = try { StatFs(appContext.filesDir.absolutePath).availableBytes } catch (_: Exception) { 0L }
        val hasCompass = hasCompassSensor(appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)
        val locMgr = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val providerEnabled = locMgr?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            locMgr?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        val perm = ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val gpsCapable: Boolean? = when {
            !providerEnabled -> false
            perm -> true
            else -> null
        }
        val gpsDetail = when {
            !providerEnabled -> "Location provider off"
            perm -> "Provider on · permission granted"
            else -> "Provider on · permission not granted yet"
        }
        val knowledgePresent = runCatching { hasActiveKnowledgePack() }.getOrDefault(false)
        return CapabilitySnapshot(
            modelInstalled = false,
            knowledgePackPresent = knowledgePresent,
            knowledgePackValid = knowledgePresent,
            knowledgePackVersion = knowledgePackVersionProvider()?.let { if (knowledgePresent) it else null },
            knowledgeCheckedAt = now,
            mapsPresent = false,
            gpsCapable = gpsCapable,
            gpsDetail = gpsDetail,
            gpsCheckedAt = now,
            compassCapable = hasCompass,
            compassDetail = if (hasCompass) "Compass sensor present" else "No compass sensor",
            compassCheckedAt = now,
            storageFreeGb = formatGb(freeBytes),
            storageCheckedAt = now,
            batteryPercent = pct,
            batteryCheckedAt = now,
            lastSelfTestAt = null,
        )
    }
}
