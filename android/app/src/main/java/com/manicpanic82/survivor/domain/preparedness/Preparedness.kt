package com.manicpanic82.survivor.domain.preparedness

import com.manicpanic82.survivor.domain.AppResult
import kotlinx.coroutines.flow.Flow

enum class PreparedKind { PLAN, CHECKLIST, INVENTORY }

/** One preparedness item (ROADMAP Phase 11 minimal). Expiry/quantity are inventory-oriented but nullable for all kinds. */
data class PreparedItem(
    val id: String,
    val label: String,
    val kind: PreparedKind,
    val quantity: String? = null,
    val expiryEpochDay: Long? = null,
    val done: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

enum class ExpiryStatus { OK, EXPIRING_SOON, EXPIRED, NO_EXPIRY }

/** Pure preparedness rules: expiry windows + completion percentage. */
object PreparednessLogic {
    const val EXPIRING_SOON_DAYS = 30L

    /**
     * [expiryEpochDay] in days since epoch, [todayEpochDay] likewise.
     * Expired when expiry < today; ExpiringSoon when 0 <= expiry-today <= 30; else OK. Null expiry -> NO_EXPIRY.
     */
    fun expiryStatus(expiryEpochDay: Long?, todayEpochDay: Long): ExpiryStatus = when {
        expiryEpochDay == null -> ExpiryStatus.NO_EXPIRY
        expiryEpochDay < todayEpochDay -> ExpiryStatus.EXPIRED
        expiryEpochDay - todayEpochDay <= EXPIRING_SOON_DAYS -> ExpiryStatus.EXPIRING_SOON
        else -> ExpiryStatus.OK
    }

    /** Days until expiry (negative when already expired); null when no expiry was recorded. */
    fun daysUntilExpiry(expiryEpochDay: Long?, todayEpochDay: Long): Long? =
        expiryEpochDay?.let { it - todayEpochDay }

    /** Percentage of items marked done (0..100, integer). Empty list -> 0 (nothing completed is recorded). */
    fun completionPercent(items: List<PreparedItem>): Int {
        if (items.isEmpty()) return 0
        val done = items.count { it.done }
        return ((done.toDouble() / items.size.toDouble()) * 100.0).toInt()
    }

    /** Short text label for an expiry state — status is always text, never colour alone. */
    fun expiryLabel(status: ExpiryStatus, daysUntil: Long?): String = when (status) {
        ExpiryStatus.NO_EXPIRY -> "No expiry recorded"
        ExpiryStatus.EXPIRED -> "Expired${if (daysUntil != null) " ${-daysUntil}d ago" else ""}"
        ExpiryStatus.EXPIRING_SOON -> if (daysUntil == 0L) "Expires today" else "Expiring soon — ${daysUntil}d left"
        ExpiryStatus.OK -> "OK — ${daysUntil}d left"
    }
}

interface PreparednessRepositoryPort {
    fun items(kind: PreparedKind): Flow<List<PreparedItem>>
    fun allItems(): Flow<List<PreparedItem>>
    suspend fun add(item: PreparedItem): AppResult<Unit>
    suspend fun toggleDone(id: String, done: Boolean): AppResult<Unit>
    suspend fun delete(id: String): AppResult<Unit>
}

/** Local-only emergency contact. [phoneNumber] is a dial string (ACTION_DIAL only — never CALL_PHONE). */
data class EmergencyContactDraft(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val note: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

interface EmergencyContactRepositoryPort {
    fun contacts(): Flow<List<EmergencyContactDraft>>
    suspend fun add(contact: EmergencyContactDraft): AppResult<Unit>
    suspend fun delete(id: String): AppResult<Unit>
}
