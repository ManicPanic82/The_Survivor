package com.manicpanic82.survivor.data.local

import android.util.Log
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.communications.NearbyKind
import com.manicpanic82.survivor.domain.communications.NearbyMessage
import com.manicpanic82.survivor.domain.communications.NearbyState
import com.manicpanic82.survivor.domain.communications.NearbyTransitions

/**
 * Pure entity <-> domain mapping for the durable nearby store (JVM-testable).
 * Unknown kind text maps to STATUS (generic, least misleading); unknown state text
 * maps via [NearbyState.fromStoredText] to FAILED (terminal, never sendable).
 * Nullable coordinates pass through unchanged. Domain has no updatedAt, so
 * domain -> entity takes [updatedAtEpochMs] explicitly.
 */
fun NearbyMessagesEntity.toDomainMessage(): NearbyMessage = NearbyMessage(
    id = id,
    kind = runCatching { NearbyKind.valueOf(kind) }.getOrDefault(NearbyKind.STATUS),
    bodyText = bodyText,
    latitude = latitude,
    longitude = longitude,
    accuracyM = accuracyM,
    createdAtEpochMs = createdAt,
    expiresAtEpochMs = expiresAt,
    senderLabel = senderLabel,
    state = NearbyState.fromStoredText(state),
)

fun NearbyMessage.toEntity(updatedAtEpochMs: Long): NearbyMessagesEntity = NearbyMessagesEntity(
    id = id,
    kind = kind.name,
    bodyText = bodyText,
    latitude = latitude,
    longitude = longitude,
    accuracyM = accuracyM,
    createdAt = createdAtEpochMs,
    expiresAt = expiresAtEpochMs,
    senderLabel = senderLabel,
    state = state.name,
    updatedAt = updatedAtEpochMs,
)

/**
 * Durable (Room v2) nearby store-forward queue with the exact semantics of the
 * in-memory domain store: validation first, dedup-by-id (insert-ignore, never
 * overwrites), expiry sweep on load, ack only QUEUED/SENT -> ACKNOWLEDGED with
 * unknown ids counted. All transition decisions reuse [NearbyTransitions].
 */
class RoomNearbyMessageStore(
    private val db: SurvivorDatabase,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    /** Incoming duplicates ignored because the id was already known. */
    var duplicateIncomingCount: Int = 0
        private set

    /** Acknowledgements received for ids this store has never seen. */
    var unknownAckCount: Int = 0
        private set

    /** Rows whose stored state text was not a known NearbyState (mapped to FAILED). */
    var unknownStateCount: Int = 0
        private set

    private fun NearbyMessagesEntity.mapped(nowEpochMs: Long): NearbyMessage {
        if (!NearbyState.isKnownStoredText(state)) {
            unknownStateCount++
            runCatching { Log.w("SurvivorNearby", "Unknown nearby state '$state' for id=$id; mapped to FAILED") }
        }
        val domain = toDomainMessage()
        return NearbyTransitions.expirySweep(domain, nowEpochMs) ?: domain
    }

    /** Sweep expiry on load, then return all messages oldest-first. */
    suspend fun all(nowEpochMs: Long = nowMs()): List<NearbyMessage> {
        expireSweep(nowEpochMs)
        return db.nearbyMessageDao().allOrderByCreated().map { it.toDomainMessage() }
    }

    suspend fun get(id: String, nowEpochMs: Long = nowMs()): NearbyMessage? =
        db.nearbyMessageDao().byId(id)?.mapped(nowEpochMs)

    /**
     * Queue a drafted message durably. Validates first; duplicate id rejected
     * (insert-ignore); already-expired is stored as EXPIRED and reported Failure.
     */
    suspend fun queue(message: NearbyMessage, nowEpochMs: Long = nowMs()): AppResult<NearbyMessage> {
        message.validationError()?.let { return AppResult.Failure(DomainError.ValidationDenied) }
        if (db.nearbyMessageDao().byId(message.id) != null) return AppResult.Failure(DomainError.ValidationDenied)
        val stored = NearbyTransitions.queuedOrExpired(message, nowEpochMs)
        val row = db.nearbyMessageDao().insertIgnore(stored.toEntity(nowEpochMs))
        if (row == -1L) return AppResult.Failure(DomainError.ValidationDenied)
        return if (stored.state == NearbyState.EXPIRED) AppResult.Failure(DomainError.ValidationDenied)
        else AppResult.Success(stored)
    }

    /** Store an incoming message. False (and counted) when the id is already known. */
    suspend fun addIncoming(message: NearbyMessage, nowEpochMs: Long = nowMs()): Boolean {
        if (db.nearbyMessageDao().byId(message.id) != null) {
            duplicateIncomingCount++
            return false
        }
        if (message.validationError() != null) return false
        val stored = NearbyTransitions.incomingStored(message, nowEpochMs)
        return db.nearbyMessageDao().insertIgnore(stored.toEntity(nowEpochMs)) != -1L
    }

    private suspend fun transition(id: String, nowEpochMs: Long, step: (NearbyMessage) -> NearbyMessage?): Boolean {
        val current = db.nearbyMessageDao().byId(id)?.toDomainMessage() ?: return false
        val next = step(current) ?: return false
        return db.nearbyMessageDao().updateState(id, next.state.name, nowEpochMs) > 0
    }

    /** Advance QUEUED -> SENT only. */
    suspend fun markSent(id: String, nowEpochMs: Long = nowMs()): Boolean =
        transition(id, nowEpochMs) { NearbyTransitions.markSent(it) }

    /** Advance QUEUED/SENT -> FAILED only. */
    suspend fun markFailed(id: String, nowEpochMs: Long = nowMs()): Boolean =
        transition(id, nowEpochMs) { NearbyTransitions.markFailed(it) }

    /**
     * Acknowledge: only QUEUED/SENT -> ACKNOWLEDGED. Unknown ids ignored+counted;
     * acks for DRAFTED/FAILED/EXPIRED/ACKNOWLEDGED ignored without counting.
     */
    suspend fun acknowledge(id: String, nowEpochMs: Long = nowMs()): Boolean {
        if (db.nearbyMessageDao().byId(id) == null) {
            unknownAckCount++
            return false
        }
        return transition(id, nowEpochMs) { NearbyTransitions.acknowledge(it) }
    }

    /** Move every non-terminal message past expiry to EXPIRED. Returns how many changed. */
    suspend fun expireSweep(nowEpochMs: Long = nowMs()): Int {
        var changed = 0
        for (row in db.nearbyMessageDao().allOrderByCreated()) {
            val domain = row.toDomainMessage()
            NearbyTransitions.expirySweep(domain, nowEpochMs)?.let { next ->
                if (db.nearbyMessageDao().updateState(row.id, next.state.name, nowEpochMs) > 0) changed++
            }
        }
        return changed
    }

    /** Messages that could be handed to a transport right now: QUEUED and not expired. */
    suspend fun sendable(nowEpochMs: Long = nowMs()): List<NearbyMessage> {
        expireSweep(nowEpochMs)
        return db.nearbyMessageDao().byStateOrderByCreated(NearbyState.QUEUED.name).map { it.toDomainMessage() }
    }
}
