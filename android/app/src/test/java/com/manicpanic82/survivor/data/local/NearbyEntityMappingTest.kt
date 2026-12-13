package com.manicpanic82.survivor.data.local

import com.manicpanic82.survivor.domain.communications.NearbyKind
import com.manicpanic82.survivor.domain.communications.NearbyMessage
import com.manicpanic82.survivor.domain.communications.NearbyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearbyEntityMappingTest {
    private fun domain(withCoords: Boolean = true) = NearbyMessage(
        id = "m1", kind = NearbyKind.HELP_REQUEST, bodyText = "Need help",
        latitude = if (withCoords) 51.5 else null,
        longitude = if (withCoords) -0.12 else null,
        accuracyM = if (withCoords) 12f else null,
        createdAtEpochMs = 1_000L, expiresAtEpochMs = 10_000L,
        senderLabel = "This phone", state = NearbyState.QUEUED,
    )

    @Test fun `domain to entity to domain roundtrips with coords`() {
        val original = domain()
        val entity = original.toEntity(updatedAtEpochMs = 2_000L)
        assertEquals(2_000L, entity.updatedAt)
        assertEquals(51.5, entity.latitude)
        assertEquals(original, entity.toDomainMessage())
    }

    @Test fun `null coords survive the roundtrip`() {
        val original = domain(withCoords = false)
        val entity = original.toEntity(updatedAtEpochMs = 3_000L)
        assertNull(entity.latitude)
        assertNull(entity.longitude)
        assertNull(entity.accuracyM)
        assertEquals(original, entity.toDomainMessage())
    }

    @Test fun `unknown stored state maps to FAILED terminal`() {
        val entity = domain().toEntity(updatedAtEpochMs = 1L).copy(state = "WIBBLING")
        val mapped = entity.toDomainMessage()
        assertEquals(NearbyState.FAILED, mapped.state)
        org.junit.Assert.assertTrue(mapped.state.isTerminal())
    }

    @Test fun `known stored states map exactly`() {
        for (state in NearbyState.entries) {
            val entity = domain().toEntity(updatedAtEpochMs = 1L).copy(state = state.name)
            assertEquals(state, entity.toDomainMessage().state)
        }
    }

    @Test fun `unknown stored kind maps to STATUS`() {
        val entity = domain().toEntity(updatedAtEpochMs = 1L).copy(kind = "SMOKE_SIGNAL")
        assertEquals(NearbyKind.STATUS, entity.toDomainMessage().kind)
    }
}
