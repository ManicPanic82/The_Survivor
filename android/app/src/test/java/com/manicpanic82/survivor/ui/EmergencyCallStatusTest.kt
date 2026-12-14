package com.manicpanic82.survivor.ui

import com.manicpanic82.survivor.domain.ConnectivityState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyCallStatusTest {

    @Test
    fun `definitely offline states warn that a call may not connect`() {
        assertTrue(EmergencyCallStatus.isNoSignal(ConnectivityState.AIRPLANE))
        assertTrue(EmergencyCallStatus.isNoSignal(ConnectivityState.MOBILE_UNAVAILABLE))
        assertEquals(
            "No signal - a call may not connect",
            EmergencyCallStatus.detail(ConnectivityState.AIRPLANE),
        )
    }

    @Test
    fun `internet-unavailable and unknown never claim no signal`() {
        // Voice does not need internet data, and UNKNOWN must not be guessed.
        assertFalse(EmergencyCallStatus.isNoSignal(ConnectivityState.INTERNET_UNAVAILABLE))
        assertFalse(EmergencyCallStatus.isNoSignal(ConnectivityState.UNKNOWN))
        assertEquals(
            "Opens your phone dialler. Survivor does not place the call.",
            EmergencyCallStatus.detail(ConnectivityState.UNKNOWN),
        )
    }

    @Test
    fun `online and intermittent keep the honest dialler handoff copy`() {
        assertFalse(EmergencyCallStatus.isNoSignal(ConnectivityState.ONLINE))
        assertFalse(EmergencyCallStatus.isNoSignal(ConnectivityState.INTERMITTENT))
        assertEquals(
            "Opens your phone dialler. Survivor does not place the call.",
            EmergencyCallStatus.detail(ConnectivityState.ONLINE),
        )
    }
}
