package com.manicpanic82.survivor.domain

import kotlinx.coroutines.flow.StateFlow

/** Thermal status bucket (mirrors PowerManager thermal constants 0..6, plus UNKNOWN). */
enum class ThermalStatus { UNKNOWN, NONE, LIGHT, MODERATE, SEVERE, CRITICAL, EMERGENCY }

enum class PowerLevel { NORMAL, CONSERVE, CRITICAL }

/**
 * Power snapshot + operating profile (ROADMAP Phase 7, ADR-0008 proposed thresholds).
 * [levelPercent] is null when the platform cannot report capacity (never invented).
 */
data class PowerSnapshot(
    val levelPercent: Int? = null,
    val charging: Boolean = false,
    val powerSaveMode: Boolean = false,
    val thermalStatus: ThermalStatus = ThermalStatus.UNKNOWN,
    val profile: PowerLevel = PowerLevel.NORMAL,
    val updatedAt: Long = 0L,
)

/** What may be shed/deferred under a power profile. Emergency functions are never shed by these flags. */
data class PowerActions(
    val deferSync: Boolean = false,
    val deferPacks: Boolean = false,
    val shedModelEnhancement: Boolean = false,
    val reduceMapRefresh: Boolean = false,
)

/** Frozen port (plan §2): `snapshot` StateFlow. */
interface PowerProfile {
    val snapshot: StateFlow<PowerSnapshot>
}

/**
 * Pure thresholds (ADR-0008 *proposed*, pending D9 device budgets — documented in IMPLEMENTATION_STATUS):
 *  - CRITICAL: level < 20% (boundary: 20% itself is CONSERVE, 19% CRITICAL), or saver mode + thermal >= MODERATE.
 *  - CONSERVE: level < 30%, or saver mode on.
 *  - NORMAL:   otherwise.
 * Charging does not change the profile label (a charging 15% battery is still scarce), it is reported in the snapshot.
 */
object PowerPolicy {
    const val CONSERVE_THRESHOLD_PERCENT = 30
    const val CRITICAL_THRESHOLD_PERCENT = 20

    fun evaluate(
        levelPercent: Int?,
        charging: Boolean = false,
        powerSaveMode: Boolean = false,
        thermalStatus: ThermalStatus = ThermalStatus.UNKNOWN,
        updatedAt: Long = 0L,
    ): PowerSnapshot {
        val level = levelPercent?.coerceIn(0, 100)
        val thermalHot = isThermalHot(thermalStatus)
        val profile = when {
            (level != null && level < CRITICAL_THRESHOLD_PERCENT) || (powerSaveMode && thermalHot) -> PowerLevel.CRITICAL
            powerSaveMode || (level != null && level < CONSERVE_THRESHOLD_PERCENT) -> PowerLevel.CONSERVE
            else -> PowerLevel.NORMAL
        }
        return PowerSnapshot(level, charging, powerSaveMode, thermalStatus, profile, updatedAt)
    }

    /** Thermal classes that make saver mode CRITICAL (MODERATE and above). */
    fun isThermalHot(thermalStatus: ThermalStatus): Boolean =
        thermalStatus == ThermalStatus.MODERATE || thermalStatus == ThermalStatus.SEVERE ||
            thermalStatus == ThermalStatus.CRITICAL || thermalStatus == ThermalStatus.EMERGENCY

    fun actionsFor(profile: PowerLevel): PowerActions = when (profile) {
        PowerLevel.NORMAL -> PowerActions()
        PowerLevel.CONSERVE, PowerLevel.CRITICAL -> PowerActions(
            deferSync = true, deferPacks = true, shedModelEnhancement = true, reduceMapRefresh = true,
        )
    }

    /** Human-readable shed list, derived only from [actionsFor] so UI copy can never over-claim. */
    fun shedDescriptions(profile: PowerLevel): List<String> {
        val a = actionsFor(profile)
        val out = mutableListOf<String>()
        if (a.deferSync) out += "sync paused"
        if (a.deferPacks) out += "downloads paused"
        if (a.shedModelEnhancement) out += "AI extras paused"
        if (a.reduceMapRefresh) out += "map updates limited"
        return out
    }

    /** Map a PowerManager thermal-throttling constant (0=NONE … 6=EMERGENCY) to [ThermalStatus]. */
    fun thermalStatusFromPlatformConstant(value: Int): ThermalStatus = when (value) {
        0 -> ThermalStatus.NONE
        1 -> ThermalStatus.LIGHT
        2 -> ThermalStatus.MODERATE
        3 -> ThermalStatus.SEVERE
        4 -> ThermalStatus.CRITICAL
        5, 6 -> ThermalStatus.EMERGENCY
        else -> ThermalStatus.UNKNOWN
    }
}
