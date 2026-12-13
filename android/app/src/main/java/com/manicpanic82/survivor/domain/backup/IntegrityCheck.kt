package com.manicpanic82.survivor.domain.backup

/**
 * Result of a SQLite `PRAGMA quick_check` (Stage 6, Phase 13 hardening).
 * Ok only for exactly one row reading "ok"; any other non-empty result is
 * Corrupt with the first offending row as detail; empty/no result is Unknown
 * (check could not run — never presented as healthy, never blocks anything).
 */
sealed interface IntegrityStatus {
    data object Ok : IntegrityStatus
    data class Corrupt(val detail: String) : IntegrityStatus
    data object Unknown : IntegrityStatus
}

/** Pure mapping of quick_check first-column rows -> [IntegrityStatus]. */
fun mapQuickCheck(rows: List<String>): IntegrityStatus {
    if (rows.isEmpty()) return IntegrityStatus.Unknown
    val cleaned = rows.map { it.trim() }
    if (cleaned.size == 1 && cleaned[0].equals("ok", ignoreCase = true)) return IntegrityStatus.Ok
    val firstBad = cleaned.firstOrNull { !it.equals("ok", ignoreCase = true) }
    return IntegrityStatus.Corrupt(firstBad ?: cleaned.joinToString("; "))
}
