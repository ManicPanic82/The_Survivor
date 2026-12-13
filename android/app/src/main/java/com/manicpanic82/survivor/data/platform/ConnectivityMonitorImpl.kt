package com.manicpanic82.survivor.data.platform

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.Settings
import com.manicpanic82.survivor.domain.ConnectivityMonitorPort
import com.manicpanic82.survivor.domain.ConnectivityState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pure mapping from capability ints -> state. Unit-tested. No pings/DNS. */
internal fun mapConnectivity(
    hasInternet: Boolean,
    validated: Boolean,
    hasCellular: Boolean,
    hasWifi: Boolean,
    airplaneOn: Boolean,
): ConnectivityState = when {
    airplaneOn && !validated -> ConnectivityState.AIRPLANE
    validated && hasInternet -> ConnectivityState.ONLINE
    hasInternet && !validated -> ConnectivityState.INTERNET_UNAVAILABLE
    hasCellular || hasWifi -> ConnectivityState.INTERNET_UNAVAILABLE
    else -> ConnectivityState.MOBILE_UNAVAILABLE
}

/** Debounce successive rapid transitions into INTERMITTENT (pure helper). */
internal fun debouncedState(previous: ConnectivityState, next: ConnectivityState, transitionsInWindow: Int): ConnectivityState =
    if (transitionsInWindow >= 3 && previous != next) ConnectivityState.INTERMITTENT else next

class ConnectivityMonitorImpl(context: Context) : ConnectivityMonitorPort {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(ConnectivityState.UNKNOWN)
    override val state: StateFlow<ConnectivityState> = _state.asStateFlow()
    private var transitionCount = 0
    private var lastChangeAt = 0L

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { refresh() }
        override fun onLost(network: Network) { refresh() }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { refresh(caps) }
    }

    init {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        try { cm.registerDefaultNetworkCallback(callback) } catch (_: Exception) { /* capability unknown */ }
        refresh()
    }

    private fun refresh(caps: NetworkCapabilities? = null) {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val effective = caps ?: cm.getNetworkCapabilities(cm.activeNetwork)
        val airplane = runCatching {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)
        val next = if (effective == null) {
            if (airplane) ConnectivityState.AIRPLANE else ConnectivityState.MOBILE_UNAVAILABLE
        } else {
            mapConnectivity(
                hasInternet = effective.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                validated = effective.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                hasCellular = effective.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                hasWifi = effective.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                airplaneOn = airplane,
            )
        }
        val now = System.currentTimeMillis()
        if (next != _state.value) {
            transitionCount = if (now - lastChangeAt < 10_000L) transitionCount + 1 else 1
            lastChangeAt = now
            _state.value = debouncedState(_state.value, next, transitionCount)
        } else {
            _state.value = next
        }
    }
}
