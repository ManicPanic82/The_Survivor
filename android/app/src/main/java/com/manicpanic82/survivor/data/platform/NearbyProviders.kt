package com.manicpanic82.survivor.data.platform

import android.content.Context
import android.bluetooth.BluetoothManager
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.CapabilityState
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.communications.NearbyMessage
import com.manicpanic82.survivor.domain.communications.NearbyProvider
import com.manicpanic82.survivor.domain.communications.SendReceipt

/**
 * Pure probe mapping (unit-tested). The probe never reports Available:
 * the S4 radio transport (scan/connect) is deferred pending device pairing
 * tests, so capability is at best Degraded with an explicit reason.
 */
object BluetoothProbeMapping {
    fun capability(bluetoothPresent: Boolean, bluetoothEnabled: Boolean): CapabilityState = when {
        !bluetoothPresent -> CapabilityState.Unavailable("Bluetooth is not present on this device")
        !bluetoothEnabled -> CapabilityState.Degraded(
            "Bluetooth is present but turned off — prototype probe only; Survivor does not turn it on or scan"
        )
        else -> CapabilityState.Degraded(
            "Bluetooth is available (probe only — no scan or connect in this stage)"
        )
    }
}

/**
 * Bluetooth presence probe for spike S4 (ROADMAP Phase 8). Reports only whether a
 * Bluetooth adapter exists and is enabled (via BluetoothManager). It does NOT scan,
 * pair, connect, or request any Bluetooth permission in this stage — no such
 * permission is declared in the manifest yet. [send] always fails typed.
 */
class BluetoothProbeProvider(context: Context) : NearbyProvider {
    private val appContext = context.applicationContext

    override fun capability(): CapabilityState {
        val manager = runCatching {
            appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        }.getOrNull()
        val adapter = runCatching { manager?.adapter }.getOrNull()
        return BluetoothProbeMapping.capability(
            bluetoothPresent = adapter != null,
            bluetoothEnabled = runCatching { adapter?.isEnabled == true }.getOrDefault(false),
        )
    }

    override suspend fun send(message: NearbyMessage): AppResult<SendReceipt> =
        AppResult.Failure(DomainError.UnsupportedCapability)
}
