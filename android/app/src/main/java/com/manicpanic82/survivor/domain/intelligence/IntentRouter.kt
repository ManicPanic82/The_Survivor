package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.CapabilityId
import com.manicpanic82.survivor.domain.CapabilityRegistrySnapshot
import com.manicpanic82.survivor.domain.CapabilityState

/** Deterministic intent taxonomy (Stage 3). Classification is rules-first, never model-based. */
enum class Intent { Emergency, KnowledgeQuery, Preparedness, Greeting, Unknown }

data class IntentResult(val intent: Intent, val confidence: Float, val matchedRule: String? = null)

/**
 * Deterministic rules FIRST (lowercased contains). Order matters: emergency > preparedness/knowledge > greeting.
 * Returns (intent, confidence, matchedRule) and never consults a model.
 */
object IntentClassifier {

    private val emergencyTerms = listOf("emergency", "injured", "bleeding", "lost", "help me now", "call 999", "call 112", "unconscious", "not breathing", "heavy bleeding")
    private val preparednessTerms = listOf("prepare", "preparedness", "checklist", "72-hour", "72 hour", "power cut", "kit", "plan for")
    private val knowledgeTerms = listOf("how to", "how do i", "what is", "what should i", "steps", "first aid")
    private val greetingTerms = listOf("hello", "hi", "hey", "good morning", "good evening")

    fun classify(text: String): IntentResult {
        val t = text.lowercase().trim()
        if (t.isEmpty()) return IntentResult(Intent.Unknown, 0.0f, "empty-input")
        emergencyTerms.firstOrNull { it in t }?.let { return IntentResult(Intent.Emergency, 0.95f, "emergency:$it") }
        preparednessTerms.firstOrNull { it in t }?.let { return IntentResult(Intent.Preparedness, 0.85f, "preparedness:$it") }
        knowledgeTerms.firstOrNull { it in t }?.let { return IntentResult(Intent.KnowledgeQuery, 0.8f, "knowledge:$it") }
        greetingTerms.firstOrNull { t == it || t.startsWith("$it ") || t.startsWith("$it,") || t.startsWith("$it!") }?.let {
            return IntentResult(Intent.Greeting, 0.9f, "greeting:$it")
        }
        return IntentResult(Intent.Unknown, 0.3f, null)
    }
}

sealed class RouteDecision {
    data class Specialist(val name: String) : RouteDecision()
    data class DeterministicOnly(val reason: String) : RouteDecision()
    data class Unavailable(val capability: CapabilityId, val fallbackText: String) : RouteDecision()
}

/**
 * Routes an intent against a capability-registry snapshot. An unavailable capability degrades
 * to deterministic/unavailable-with-fallback-text — it must never throw or block emergency guidance.
 */
object SpecialistRouter {

    fun route(intent: Intent, snapshot: CapabilityRegistrySnapshot): RouteDecision {
        val model = snapshot.state(CapabilityId.MODEL)
        return when (intent) {
            Intent.Emergency -> RouteDecision.Specialist("emergency-response")
            Intent.KnowledgeQuery, Intent.Preparedness -> when (model) {
                is CapabilityState.Available -> RouteDecision.Specialist(
                    if (intent == Intent.Preparedness) "preparedness" else "knowledge",
                )
                is CapabilityState.Degraded -> RouteDecision.DeterministicOnly(
                    "AI model degraded (${model.detail}); deterministic local guidance only.",
                )
                is CapabilityState.Unavailable -> RouteDecision.Unavailable(
                    CapabilityId.MODEL,
                    "No AI model available (${model.detail}); use deterministic stored guidance or the Emergency screen.",
                )
            }
            Intent.Greeting -> RouteDecision.DeterministicOnly("Greeting needs no specialist or model.")
            Intent.Unknown -> RouteDecision.DeterministicOnly("Intent unknown; deterministic stored guidance only.")
        }
    }
}
