package com.manicpanic82.survivor.data.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.manicpanic82.survivor.domain.PowerPolicy
import com.manicpanic82.survivor.domain.PowerProfile
import com.manicpanic82.survivor.domain.PowerSnapshot
import com.manicpanic82.survivor.domain.ThermalStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Platform power (Phase 7, ADR-0008 proposed thresholds in [PowerPolicy]).
 * Refreshes on ACTION_BATTERY_CHANGED, ACTION_POWER_SAVE_MODE_CHANGED, thermal-status
 * callbacks and on construction via [refreshNow] poll. Thermal status uses
 * PowerManager.currentThermalStatus + addThermalStatusListener (API 29+ capability,
 * wrapped try/catch -> UNKNOWN): there is no background polling loop.
 */
class PowerProfileImpl(context: Context) : PowerProfile {
    private val appContext = context.applicationContext
    private val _snapshot = MutableStateFlow(readNow())
    override val snapshot: StateFlow<PowerSnapshot> = _snapshot.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { refreshNow() }
    }

    init {
        runCatching {
            appContext.registerReceiver(
                receiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_BATTERY_CHANGED)
                    addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                },
            )
        }
        runCatching {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.addThermalStatusListener { refreshNow() }
        }
        refreshNow()
    }

    fun refreshNow() { _snapshot.value = readNow() }

    private fun readNow(): PowerSnapshot {
        val now = System.currentTimeMillis()
        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        var level: Int? = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
        val sticky = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        if (sticky != null) {
            val l = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val s = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (l >= 0 && s > 0) level = ((l.toFloat() / s.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val saver = runCatching { pm?.isPowerSaveMode == true }.getOrDefault(false)
        val thermal = thermalStatus(pm)
        return PowerPolicy.evaluate(level, charging, saver, thermal, now)
    }

    private fun thermalStatus(pm: PowerManager?): ThermalStatus = try {
        @Suppress("WrongConstant")
        val v = pm?.currentThermalStatus ?: return ThermalStatus.UNKNOWN
        PowerPolicy.thermalStatusFromPlatformConstant(v)
    } catch (e: Exception) { ThermalStatus.UNKNOWN }
        catch (e: NoSuchMethodError) { ThermalStatus.UNKNOWN }
}
