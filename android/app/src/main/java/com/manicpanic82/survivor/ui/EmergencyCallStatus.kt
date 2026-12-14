package com.manicpanic82.survivor.ui

import com.manicpanic82.survivor.domain.ConnectivityState

/**
 * Pure copy/decision helper for the persistent emergency call strip and the call
 * confirm dialog. UI-agnostic so it can be unit-tested without Compose.
 *
 * "No signal" is only claimed when the platform definitively reports no network:
 *  - AIRPLANE: radios are off.
 *  - MOBILE_UNAVAILABLE: there is no active network at all.
 *
 * INTERNET_UNAVAILABLE can still carry a cellular voice network (voice does not
 * need internet data), and UNKNOWN is never guessed - both keep the neutral,
 * honest dialler-handoff copy.
 */
object EmergencyCallStatus {

    /** True only for states where a call is known to be unable to connect. */
    fun isNoSignal(state: ConnectivityState): Boolean = when (state) {
        ConnectivityState.AIRPLANE, ConnectivityState.MOBILE_UNAVAILABLE -> true
        ConnectivityState.ONLINE, ConnectivityState.INTERNET_UNAVAILABLE,
        ConnectivityState.INTERMITTENT, ConnectivityState.UNKNOWN -> false
    }

    /** Honest second line for the call strip. Never claims the app places the call. */
    fun detail(state: ConnectivityState): String = if (isNoSignal(state)) {
        "No signal - a call may not connect"
    } else {
        "Opens your phone dialler. Survivor does not place the call."
    }
}
