package com.manicpanic82.survivor.data.platform

import com.manicpanic82.survivor.domain.ConnectivityState
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectivityMappingTest {
    @Test fun `connectivity mapping`() {
        assertEquals(ConnectivityState.ONLINE, mapConnectivity(true, true, false, true, false))
        assertEquals(ConnectivityState.INTERNET_UNAVAILABLE, mapConnectivity(true, false, false, true, false))
        assertEquals(ConnectivityState.MOBILE_UNAVAILABLE, mapConnectivity(false, false, false, false, false))
        assertEquals(ConnectivityState.AIRPLANE, mapConnectivity(false, false, false, false, true))
        assertEquals(ConnectivityState.INTERMITTENT, debouncedState(ConnectivityState.ONLINE, ConnectivityState.MOBILE_UNAVAILABLE, 3))
        assertEquals(ConnectivityState.MOBILE_UNAVAILABLE, debouncedState(ConnectivityState.ONLINE, ConnectivityState.MOBILE_UNAVAILABLE, 1))
    }
}
