package com.manicpanic82.survivor.domain.communications

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.CapabilityState
import com.manicpanic82.survivor.domain.DomainError

/** Nearby message kinds (ROADMAP Phase 8). Compact format only — no transport is implied by kind. */
enum class NearbyKind { HELP_REQUEST, STATUS, LOCATION_SHARE, MEETING_POINT }

/**
 * Message lifecycle. Every state is distinct and must never be collapsed (ROADMAP §8 comms):
 * Drafted -> Queued -> Sent -> Acknowledged, with Failed as the failure branch and
 * Expired as a terminal state reached by the expiry sweep. "Delivered" is never used:
 * only an explicit acknowledgement may advance a message to Acknowledged.
 */
enum class NearbyState {
    DRAFTED, QUEUED, SENT, ACKNOWLEDGED, FAILED, EXPIRED;

    /** Exact UI chip label. States always render as text, never colour alone. */
    fun label(): String = when (this) {
        DRAFTED -> "Drafted"
        QUEUED -> "Queued"
        SENT -> "Sent"
        ACKNOWLEDGED -> "Acknowledged"
        FAILED -> "Failed"
        EXPIRED -> "Expired"
    }

    /** Terminal states never transition again. */
    fun isTerminal(): Boolean = this == ACKNOWLEDGED || this == FAILED || this == EXPIRED

    companion object {
        /**
         * Stored TEXT -> state (Room v2 durable store, Stage 6).
         * Unknown text (corrupt row or a future app version's state) maps to FAILED:
         * FAILED is terminal, never sendable and never acknowledgeable, so an
         * unrecognised row can never be silently treated as queued/sent. Callers
         * in the data layer additionally count/log the unknown raw value.
         */
        fun fromStoredText(raw: String): NearbyState =
            entries.firstOrNull { it.name == raw } ?: FAILED

        /** True when [raw] is not a known state name (see [fromStoredText]). */
        fun isKnownStoredText(raw: String): Boolean = entries.any { it.name == raw }
    }
}

/**
 * Pure lifecycle transitions for nearby messages (Stage 6 factorisation).
 * Shared verbatim by the in-memory [NearbyMessageStore] (JVM-tested) and the
 * durable Room store in data/local, so both enforce identical ack/expiry rules.
 * Each function returns the message in its next state, or null when the
 * transition is not legal from the current state (no-op).
 */
object NearbyTransitions {
    /** DRAFTED -> QUEUED; already-expired at [nowEpochMs] -> EXPIRED. Null only via validation (caller checks). */
    fun queuedOrExpired(message: NearbyMessage, nowEpochMs: Long): NearbyMessage =
        if (message.isExpiredAt(nowEpochMs)) message.copy(state = NearbyState.EXPIRED)
        else message.copy(state = NearbyState.QUEUED)

    /** Incoming message as stored: expired draft becomes EXPIRED, otherwise unchanged. */
    fun incomingStored(message: NearbyMessage, nowEpochMs: Long): NearbyMessage =
        if (message.isExpiredAt(nowEpochMs)) message.copy(state = NearbyState.EXPIRED) else message

    /** QUEUED -> SENT only. */
    fun markSent(current: NearbyMessage): NearbyMessage? =
        if (current.state == NearbyState.QUEUED) current.copy(state = NearbyState.SENT) else null

    /** QUEUED/SENT -> FAILED only. */
    fun markFailed(current: NearbyMessage): NearbyMessage? =
        if (current.state == NearbyState.QUEUED || current.state == NearbyState.SENT)
            current.copy(state = NearbyState.FAILED) else null

    /** QUEUED/SENT -> ACKNOWLEDGED only. */
    fun acknowledge(current: NearbyMessage): NearbyMessage? =
        if (current.state == NearbyState.QUEUED || current.state == NearbyState.SENT)
            current.copy(state = NearbyState.ACKNOWLEDGED) else null

    /** DRAFTED/QUEUED/SENT past expiry -> EXPIRED; terminal states untouched. */
    fun expirySweep(current: NearbyMessage, nowEpochMs: Long): NearbyMessage? {
        val expirable = current.state == NearbyState.DRAFTED ||
            current.state == NearbyState.QUEUED || current.state == NearbyState.SENT
        return if (expirable && current.isExpiredAt(nowEpochMs))
            current.copy(state = NearbyState.EXPIRED) else null
    }
}

/** One nearby message. Location fields are null unless the user explicitly opted to include a fix. */
data class NearbyMessage(
    val id: String,
    val kind: NearbyKind,
    val bodyText: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyM: Float? = null,
    val createdAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val senderLabel: String,
    val state: NearbyState = NearbyState.DRAFTED,
) {
    /** True when the message is past its expiry at [nowEpochMs]. Expiry is inclusive: now >= expires is expired. */
    fun isExpiredAt(nowEpochMs: Long): Boolean = nowEpochMs >= expiresAtEpochMs

    /** Expiry must be strictly after creation; location (when present) must be in range. */
    fun validationError(): String? = when {
        id.isBlank() -> "Message id must not be blank"
        bodyText.isBlank() -> "Message text must not be blank"
        expiresAtEpochMs <= createdAtEpochMs -> "Expiry must be after creation time"
        latitude != null && (latitude < -90.0 || latitude > 90.0) -> "Latitude out of range"
        longitude != null && (longitude < -180.0 || longitude > 180.0) -> "Longitude out of range"
        else -> null
    }
}

/** Receipt returned only by a provider that actually handed a message to a transport. */
data class SendReceipt(
    val messageId: String,
    val attemptedAtEpochMs: Long,
    val channel: String,
)

/**
 * Nearby transport port (spike S4). [capability] is honest: a provider without a live
 * radio session must report Unavailable/Degraded with a reason, never Available.
 */
interface NearbyProvider {
    fun capability(): CapabilityState
    suspend fun send(message: NearbyMessage): AppResult<SendReceipt>
}

/**
 * Production default until the S4 radio transport spike passes: no session, no scanning,
 * no connection attempts. Sending always fails with a typed [DomainError.UnsupportedCapability]
 * and [capability] carries the exact reason shown in the UI.
 */
class UnavailableNearbyProvider : NearbyProvider {
    override fun capability(): CapabilityState = CapabilityState.Unavailable(REASON)

    override suspend fun send(message: NearbyMessage): AppResult<SendReceipt> =
        AppResult.Failure(DomainError.UnsupportedCapability)

    companion object {
        const val REASON = "No nearby session — Bluetooth/Wi-Fi Direct prototype not enabled"
    }
}

/**
 * Pure in-memory store-forward logic for nearby messages (ROADMAP Phase 8).
 *
 * Stage 6: production wiring uses the durable Room store (data/local), which
 * reuses the same [NearbyTransitions] rules; this in-memory store remains the
 * JVM-tested reference implementation. Rules enforced here:
 *  - validation: expiry must be strictly after creation ([NearbyMessage.validationError]);
 *  - dedup: a second message with an already-known id is ignored and counted;
 *  - queue: only DRAFTED -> QUEUED (an already-expired draft becomes EXPIRED instead of queued);
 *  - ack: only QUEUED/SENT -> ACKNOWLEDGED; unknown ids are ignored and counted;
 *  - expiry sweep: DRAFTED/QUEUED/SENT past expiry become EXPIRED (terminal) and
 *    are excluded from [sendable]. ACKNOWLEDGED/FAILED are terminal and untouched.
 */
class NearbyMessageStore {
    private val byId = LinkedHashMap<String, NearbyMessage>()

    /** Incoming duplicates ignored because the id was already known. */
    var duplicateIncomingCount: Int = 0
        private set

    /** Acknowledgements received for ids this store has never seen. */
    var unknownAckCount: Int = 0
        private set

    fun get(id: String): NearbyMessage? = byId[id]

    fun all(): List<NearbyMessage> = byId.values.toList()

    /**
     * Queue a drafted message. Validates first; a duplicate id is rejected (never overwritten);
     * a message already past expiry at [nowEpochMs] is stored as EXPIRED and reported as a failure
     * so the caller does not believe it queued.
     */
    fun queue(message: NearbyMessage, nowEpochMs: Long): AppResult<NearbyMessage> {
        message.validationError()?.let { return AppResult.Failure(DomainError.ValidationDenied) }
        if (byId.containsKey(message.id)) return AppResult.Failure(DomainError.ValidationDenied)
        val stored = NearbyTransitions.queuedOrExpired(message, nowEpochMs)
        byId[message.id] = stored
        return if (stored.state == NearbyState.EXPIRED) AppResult.Failure(DomainError.ValidationDenied)
        else AppResult.Success(stored)
    }

    /** Store an incoming message. Returns false (and counts the duplicate) when the id is already known. */
    fun addIncoming(message: NearbyMessage, nowEpochMs: Long): Boolean {
        if (byId.containsKey(message.id)) {
            duplicateIncomingCount++
            return false
        }
        if (message.validationError() != null) return false
        byId[message.id] = NearbyTransitions.incomingStored(message, nowEpochMs)
        return true
    }

    /** Advance QUEUED/SENT -> SENT only. Any other state (or unknown id) is ignored. */
    fun markSent(id: String): Boolean {
        val current = byId[id] ?: return false
        val next = NearbyTransitions.markSent(current) ?: return false
        byId[id] = next
        return true
    }

    /** Advance QUEUED/SENT -> FAILED only. */
    fun markFailed(id: String): Boolean {
        val current = byId[id] ?: return false
        val next = NearbyTransitions.markFailed(current) ?: return false
        byId[id] = next
        return true
    }

    /**
     * Acknowledge a message: only QUEUED/SENT advance to ACKNOWLEDGED.
     * Unknown ids are ignored and counted in [unknownAckCount]; acks for
     * DRAFTED/FAILED/EXPIRED/ACKNOWLEDGED messages are ignored without counting.
     */
    fun acknowledge(id: String): Boolean {
        val current = byId[id]
        if (current == null) {
            unknownAckCount++
            return false
        }
        val next = NearbyTransitions.acknowledge(current) ?: return false
        byId[id] = next
        return true
    }

    /** Move every non-terminal message past its expiry to EXPIRED. Returns how many changed. */
    fun expireSweep(nowEpochMs: Long): Int {
        var changed = 0
        for ((id, message) in byId.entries.toList()) {
            NearbyTransitions.expirySweep(message, nowEpochMs)?.let { next ->
                byId[id] = next
                changed++
            }
        }
        return changed
    }

    /** Messages that could be handed to a transport right now: QUEUED and not expired. */
    fun sendable(nowEpochMs: Long): List<NearbyMessage> {
        expireSweep(nowEpochMs)
        return byId.values.filter { it.state == NearbyState.QUEUED }
    }
}
