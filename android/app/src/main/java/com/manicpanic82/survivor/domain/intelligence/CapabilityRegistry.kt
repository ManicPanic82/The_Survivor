package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.CapabilityId
import com.manicpanic82.survivor.domain.CapabilityRegistry
import com.manicpanic82.survivor.domain.CapabilityRegistrySnapshot
import com.manicpanic82.survivor.domain.CapabilitySnapshot
import com.manicpanic82.survivor.domain.CapabilityState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure merge: base readiness snapshot + provider states -> registry snapshot.
 * Model is Degraded ("no AI model installed") when the deterministic provider is present,
 * Unavailable only when a NoModel-only config says so explicitly (see AppContainer wiring).
 */
object CapabilityRegistryMerge {
    fun merge(
        base: CapabilitySnapshot,
        providerStates: Map<CapabilityId, CapabilityState>,
        updatedAt: Long? = null,
    ): CapabilityRegistrySnapshot {
        val derived = mutableMapOf<CapabilityId, CapabilityState>()
        derived[CapabilityId.MODEL] = when {
            base.modelInstalled && base.modelLoadable -> CapabilityState.Available(base.modelVersion?.let { "v$it" })
            base.modelInstalled -> CapabilityState.Degraded("model installed but not loadable")
            else -> CapabilityState.Unavailable("no AI model installed")
        }
        derived[CapabilityId.KNOWLEDGE] = if (base.knowledgePackPresent && base.knowledgePackValid) {
            CapabilityState.Available(base.knowledgePackVersion?.let { "v$it" })
        } else {
            CapabilityState.Unavailable("no valid knowledge pack")
        }
        derived[CapabilityId.MAPS] = if (base.mapsPresent) CapabilityState.Available(base.mapsRegion) else CapabilityState.Unavailable("no map pack installed")
        derived[CapabilityId.GPS] = when (base.gpsCapable) {
            true -> CapabilityState.Available(base.gpsDetail)
            false -> CapabilityState.Unavailable(base.gpsDetail ?: "GPS unavailable")
            null -> CapabilityState.Degraded(base.gpsDetail ?: "GPS not checked")
        }
        derived[CapabilityId.COMPASS] = when (base.compassCapable) {
            true -> CapabilityState.Available(base.compassDetail)
            false -> CapabilityState.Unavailable(base.compassDetail ?: "no compass sensor")
            null -> CapabilityState.Degraded(base.compassDetail ?: "compass not checked")
        }
        derived[CapabilityId.STORAGE] = CapabilityState.Available(base.storageFreeGb?.let { "%.1f GB free".format(it) })
        derived[CapabilityId.BATTERY] = CapabilityState.Available(base.batteryPercent?.let { "$it%" })
        // Explicit provider states win over derived defaults (e.g. MODEL Degraded for deterministic, VOICE Unavailable).
        derived.putAll(providerStates)
        return CapabilityRegistrySnapshot(base = base, states = derived, updatedAt = updatedAt)
    }
}

class CapabilityRegistryImpl(initial: CapabilityRegistrySnapshot = CapabilityRegistrySnapshot()) : CapabilityRegistry {
    private val _snapshot = MutableStateFlow(initial)
    override val snapshot: StateFlow<CapabilityRegistrySnapshot> = _snapshot.asStateFlow()

    override fun state(id: CapabilityId): CapabilityState = _snapshot.value.state(id)

    override fun update(base: CapabilitySnapshot, providerStates: Map<CapabilityId, CapabilityState>) {
        _snapshot.value = CapabilityRegistryMerge.merge(base, providerStates, updatedAt = System.currentTimeMillis())
    }
}

/** In-memory provenance sink: collects refs only (ids/versions), never content. */
class InMemoryProvenanceRecorder : com.manicpanic82.survivor.domain.ProvenanceRecorder {
    private val _recorded = mutableListOf<String>()
    override val recorded: List<String> get() = _recorded.toList()
    override fun record(ref: String) { _recorded.add(ref) }
}
