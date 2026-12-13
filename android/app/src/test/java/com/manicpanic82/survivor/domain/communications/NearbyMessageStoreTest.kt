package com.manicpanic82.survivor.domain.communications

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.CapabilityState
import com.manicpanic82.survivor.domain.DomainError
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyMessageStoreTest {
    private fun message(
        id: String = "m1",
        createdAt: Long = 1_000L,
        expiresAt: Long = 10_000L,
        state: NearbyState = NearbyState.DRAFTED,
    ) = NearbyMessage(
        id = id,
        kind = NearbyKind.HELP_REQUEST,
        bodyText = "Need help",
        createdAtEpochMs = createdAt,
        expiresAtEpochMs = expiresAt,
        senderLabel = "This phone",
        state = state,
    )

    @Test fun `queue advances drafted to queued`() {
        val store = NearbyMessageStore()
        val result = store.queue(message(), nowEpochMs = 1_500L)
        assertTrue(result is AppResult.Success)
        assertEquals(NearbyState.QUEUED, store.get("m1")?.state)
    }

    @Test fun `expiry must be strictly after creation`() {
        val store = NearbyMessageStore()
        assertTrue(store.queue(message(expiresAt = 1_000L), nowEpochMs = 500L) is AppResult.Failure)
        assertTrue(store.queue(message(expiresAt = 999L), nowEpochMs = 500L) is AppResult.Failure)
        assertEquals(null, store.get("m1"))
    }

    @Test fun `already expired message is not queued as sendable`() {
        val store = NearbyMessageStore()
        val result = store.queue(message(), nowEpochMs = 10_000L)
        assertTrue(result is AppResult.Failure)
        assertEquals(NearbyState.EXPIRED, store.get("m1")?.state)
        assertTrue(store.sendable(nowEpochMs = 10_000L).isEmpty())
    }

    @Test fun `incoming duplicate id is ignored and counted`() {
        val store = NearbyMessageStore()
        assertTrue(store.addIncoming(message(state = NearbyState.QUEUED), nowEpochMs = 1_500L))
        assertFalse(store.addIncoming(message(state = NearbyState.QUEUED), nowEpochMs = 1_600L))
        assertEquals(1, store.duplicateIncomingCount)
        assertEquals(1, store.all().size)
    }

    @Test fun `queueing a duplicate id is rejected`() {
        val store = NearbyMessageStore()
        assertTrue(store.queue(message(), nowEpochMs = 1_500L) is AppResult.Success)
        assertTrue(store.queue(message(), nowEpochMs = 1_600L) is AppResult.Failure)
    }

    @Test fun `expiry sweep moves queued and sent to expired and excludes from sendable`() {
        val store = NearbyMessageStore()
        store.queue(message(id = "a"), nowEpochMs = 1_500L)
        store.queue(message(id = "b"), nowEpochMs = 1_500L)
        assertTrue(store.markSent("b"))
        assertEquals(2, store.expireSweep(nowEpochMs = 10_000L))
        assertEquals(NearbyState.EXPIRED, store.get("a")?.state)
        assertEquals(NearbyState.EXPIRED, store.get("b")?.state)
        assertTrue(store.sendable(nowEpochMs = 10_000L).isEmpty())
    }

    @Test fun `expiry sweep leaves acknowledged and failed untouched`() {
        val store = NearbyMessageStore()
        store.queue(message(id = "a"), nowEpochMs = 1_500L)
        store.queue(message(id = "b"), nowEpochMs = 1_500L)
        assertTrue(store.acknowledge("a"))
        assertTrue(store.markFailed("b"))
        assertEquals(0, store.expireSweep(nowEpochMs = 20_000L))
        assertEquals(NearbyState.ACKNOWLEDGED, store.get("a")?.state)
        assertEquals(NearbyState.FAILED, store.get("b")?.state)
    }

    @Test fun `sendable returns only queued unexpired messages`() {
        val store = NearbyMessageStore()
        store.queue(message(id = "a"), nowEpochMs = 1_500L)
        store.queue(message(id = "b"), nowEpochMs = 1_500L)
        assertTrue(store.markSent("b"))
        assertEquals(listOf("a"), store.sendable(nowEpochMs = 2_000L).map { it.id })
    }

    @Test fun `ack advances queued and sent only`() {
        val store = NearbyMessageStore()
        store.queue(message(id = "q"), nowEpochMs = 1_500L)
        store.queue(message(id = "s"), nowEpochMs = 1_500L)
        store.queue(message(id = "d"), nowEpochMs = 1_500L)
        assertTrue(store.markSent("s"))
        assertTrue(store.acknowledge("q"))
        assertTrue(store.acknowledge("s"))
        assertEquals(NearbyState.ACKNOWLEDGED, store.get("q")?.state)
        assertEquals(NearbyState.ACKNOWLEDGED, store.get("s")?.state)
        // Re-acknowledging ACKNOWLEDGED is ignored (terminal), not an error.
        assertFalse(store.acknowledge("q"))
        assertEquals(NearbyState.ACKNOWLEDGED, store.get("q")?.state)
    }

    @Test fun `ack of drafted failed and expired is ignored`() {
        val store = NearbyMessageStore()
        assertTrue(store.addIncoming(message(id = "draft", state = NearbyState.DRAFTED), nowEpochMs = 1_500L))
        store.queue(message(id = "fail"), nowEpochMs = 1_500L)
        assertTrue(store.markFailed("fail"))
        assertFalse(store.acknowledge("draft"))
        assertFalse(store.acknowledge("fail"))
        assertEquals(NearbyState.DRAFTED, store.get("draft")?.state)
        assertEquals(NearbyState.FAILED, store.get("fail")?.state)
        assertEquals(0, store.unknownAckCount)
    }

    @Test fun `ack of unknown id is ignored and counted`() {
        val store = NearbyMessageStore()
        assertFalse(store.acknowledge("nope"))
        assertFalse(store.acknowledge("also-nope"))
        assertEquals(2, store.unknownAckCount)
    }

    @Test fun `markSent and markFailed follow the lifecycle`() {
        val store = NearbyMessageStore()
        store.queue(message(id = "a"), nowEpochMs = 1_500L)
        assertTrue(store.markSent("a"))
        assertEquals(NearbyState.SENT, store.get("a")?.state)
        assertFalse(store.markSent("a")) // SENT -> SENT is not a transition
        assertTrue(store.markFailed("a"))
        assertEquals(NearbyState.FAILED, store.get("a")?.state)
        assertFalse(store.markSent("a")) // FAILED is terminal
        assertFalse(store.markSent("missing"))
    }

    @Test fun `state labels are distinct and never collapsed`() {
        val labels = NearbyState.entries.map { it.label() }
        assertEquals(NearbyState.entries.size, labels.toSet().size)
        assertEquals("Drafted", NearbyState.DRAFTED.label())
        assertEquals("Queued", NearbyState.QUEUED.label())
        assertEquals("Sent", NearbyState.SENT.label())
        assertEquals("Acknowledged", NearbyState.ACKNOWLEDGED.label())
        assertEquals("Failed", NearbyState.FAILED.label())
        assertEquals("Expired", NearbyState.EXPIRED.label())
    }

    @Test fun `location fields validate range`() {
        val bad = message().copy(latitude = 999.0)
        assertTrue(bad.validationError() != null)
        val ok = message().copy(latitude = 51.5, longitude = -0.12, accuracyM = 12f)
        assertEquals(null, ok.validationError())
    }
}

class NearbyProviderUnavailableTest {
    @Test fun `unavailable provider reports exact reason and typed failure`() = runTest {
        val provider = UnavailableNearbyProvider()
        val capability = provider.capability()
        assertTrue(capability is CapabilityState.Unavailable)
        assertEquals(
            "No nearby session — Bluetooth/Wi-Fi Direct prototype not enabled",
            (capability as CapabilityState.Unavailable).detail,
        )
        val msg = NearbyMessage(
            id = "m1", kind = NearbyKind.STATUS, bodyText = "ok",
            createdAtEpochMs = 1_000L, expiresAtEpochMs = 2_000L, senderLabel = "This phone",
        )
        val result = provider.send(msg)
        assertTrue(result is AppResult.Failure)
        assertEquals(DomainError.UnsupportedCapability, (result as AppResult.Failure).error)
    }
}
