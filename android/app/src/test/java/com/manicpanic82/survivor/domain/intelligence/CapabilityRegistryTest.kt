package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.CapabilityId
import com.manicpanic82.survivor.domain.CapabilitySnapshot
import com.manicpanic82.survivor.domain.CapabilityState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityRegistryTest {

    @Test fun `merge derives unavailable model when none installed`() {
        val snap = CapabilityRegistryMerge.merge(CapabilitySnapshot(modelInstalled = false), emptyMap())
        assertTrue(snap.state(CapabilityId.MODEL) is CapabilityState.Unavailable)
    }

    @Test fun `merge marks installed-but-not-loadable model degraded`() {
        val snap = CapabilityRegistryMerge.merge(CapabilitySnapshot(modelInstalled = true, modelLoadable = false), emptyMap())
        assertTrue(snap.state(CapabilityId.MODEL) is CapabilityState.Degraded)
    }

    @Test fun `explicit provider state wins over derived defaults`() {
        val snap = CapabilityRegistryMerge.merge(
            CapabilitySnapshot(modelInstalled = false),
            mapOf(CapabilityId.MODEL to CapabilityState.Degraded("no AI model installed")),
        )
        val state = snap.state(CapabilityId.MODEL)
        assertTrue(state is CapabilityState.Degraded)
        assertEquals("no AI model installed", (state as CapabilityState.Degraded).detail)
    }

    @Test fun `registry impl exposes updated snapshot via StateFlow`() {
        val registry = CapabilityRegistryImpl()
        registry.update(
            CapabilitySnapshot(knowledgePackPresent = true, knowledgePackValid = true, knowledgePackVersion = "0.1.0"),
            mapOf(CapabilityId.VOICE to CapabilityState.Unavailable("no speech pack")),
        )
        assertTrue(registry.state(CapabilityId.KNOWLEDGE) is CapabilityState.Available)
        assertTrue(registry.state(CapabilityId.VOICE) is CapabilityState.Unavailable)
        assertEquals(registry.snapshot.value.state(CapabilityId.MAPS), registry.state(CapabilityId.MAPS))
    }

    @Test fun `router degrades instead of erroring when model unavailable`() {
        val snap = CapabilityRegistryMerge.merge(CapabilitySnapshot(), emptyMap())
        val decision = SpecialistRouter.route(Intent.KnowledgeQuery, snap)
        assertTrue(decision is RouteDecision.Unavailable)
        assertEquals(CapabilityId.MODEL, (decision as RouteDecision.Unavailable).capability)
        assertTrue(decision.fallbackText.contains("deterministic", ignoreCase = true))
    }

    @Test fun `router sends emergency to specialist regardless of model state`() {
        val snap = CapabilityRegistryMerge.merge(CapabilitySnapshot(), emptyMap())
        assertEquals(RouteDecision.Specialist("emergency-response"), SpecialistRouter.route(Intent.Emergency, snap))
    }

    @Test fun `router uses specialist when model is available`() {
        val snap = CapabilityRegistryMerge.merge(CapabilitySnapshot(modelInstalled = true, modelLoadable = true), emptyMap())
        assertEquals(RouteDecision.Specialist("knowledge"), SpecialistRouter.route(Intent.KnowledgeQuery, snap))
        assertEquals(RouteDecision.Specialist("preparedness"), SpecialistRouter.route(Intent.Preparedness, snap))
    }
}
