package com.manicpanic82.survivor.domain

/**
 * Severity levels for knowledge records.
 */
enum class Severity {
    LOW,
    MODERATE,
    HIGH,
    CRITICAL
}

/**
 * Review status of a knowledge record.
 * SAMPLE_UNREVIEWED records must ALWAYS be labelled as sample/unverified in the UI.
 */
enum class ReviewStatus {
    REVIEWED,
    SAMPLE_UNREVIEWED,
    STALE
}

/**
 * A single structured knowledge record.
 *
 * @property id Stable identifier across versions
 * @property version Version string of this record (e.g. "0.1-sample")
 * @property title Human-readable title
 * @property domain Category (e.g. "navigation", "first-aid", "shelter")
 * @property severity Severity if applicable
 * @property sourceOrg Organisation the content derives from
 * @property reviewStatus Review state — SAMPLE_UNREVIEWED must be watermarked in UI
 * @property steps Ordered procedure steps
 * @property warnings Warnings and contraindications
 * @property contraindications Things not to do / when not to apply
 * @property region Applicable region code (e.g. "UK")
 * @property keywords Search keywords for deterministic scoring
 */
data class KnowledgeRecord(
    val id: String,
    val version: String,
    val title: String,
    val domain: String,
    val severity: Severity,
    val sourceOrg: String,
    val reviewStatus: ReviewStatus,
    val steps: List<String>,
    val warnings: List<String>,
    val contraindications: List<String>,
    val region: String = "UK",
    val keywords: List<String> = emptyList()
)

/**
 * A search hit with score and the record it matched.
 * Unverified/stale hits must be labelled in the UI.
 */
data class KnowledgeHit(
    val record: KnowledgeRecord,
    val score: Int
) {
    val isUnverified: Boolean get() = record.reviewStatus != ReviewStatus.REVIEWED
    val isSample: Boolean get() = record.reviewStatus == ReviewStatus.SAMPLE_UNREVIEWED
    val isStale: Boolean get() = record.reviewStatus == ReviewStatus.STALE
}

/**
 * Watermarked SAMPLE knowledge set for Stage 1.
 *
 * Every record here is SAMPLE_UNREVIEWED and must never be presented as
 * reviewed/authoritative guidance. Content is concise factual general
 * guidance only — no diagnosis claims, no invented procedures.
 */
object SampleKnowledge {

    val records: List<KnowledgeRecord> = listOf(
        KnowledgeRecord(
            id = "lost-outdoors-stop-and-call",
            version = "0.1-sample",
            title = "Lost outdoors — stop and call for help",
            domain = "navigation",
            severity = Severity.HIGH,
            sourceOrg = "SAMPLE — not yet sourced from an authoritative body",
            reviewStatus = ReviewStatus.SAMPLE_UNREVIEWED,
            steps = listOf(
                "Stop walking. Continuing without a known direction usually makes the situation worse.",
                "Sit down somewhere safe to think. Check yourself and anyone with you for injury.",
                "If you have mobile signal, call 999 / 112 and describe your location as precisely as you can.",
                "If you do not know where you are, state the last place or feature you recognised and the direction you travelled.",
                "Stay in place once you have called, unless staying is unsafe. Keep your phone on and conserve battery.",
                "Make yourself visible or audible: use a whistle, torch flashes, or bright clothing if available."
            ),
            warnings = listOf(
                "Do not rely on a phone compass or map app if the map data is old, missing, or does not cover your area.",
                "Do not attempt to cross rivers, cliffs, or unfamiliar terrain in poor visibility."
            ),
            contraindications = listOf(
                "If stopping means remaining in immediate danger (rising water, avalanche risk, hypothermia exposure with no shelter), move only as far as needed to reach safety, then stop and call."
            ),
            keywords = listOf("lost", "outdoors", "walking", "hiking", "navigation", "stop", "call", "stuck", "direction", "dark", "fading light")
        ),
        KnowledgeRecord(
            id = "keep-warm-and-signal",
            version = "0.1-sample",
            title = "Keep warm and signal for rescue",
            domain = "shelter",
            severity = Severity.MODERATE,
            sourceOrg = "SAMPLE — not yet sourced from an authoritative body",
            reviewStatus = ReviewStatus.SAMPLE_UNREVIEWED,
            steps = listOf(
                "Put on dry layers if available; windproof outer layer reduces heat loss.",
                "Shelter from wind and rain using terrain, trees, or a bivvy/tarp if carried.",
                "Eat and drink small amounts if you are able and have supplies.",
                "Signal at regular intervals: three whistle blasts or torch flashes, pause, repeat.",
                "Keep your phone warm against your body to preserve battery.",
                "If night is falling, prepare to stay put safely until daylight."
            ),
            warnings = listOf(
                "Do not light a fire in dry or windy conditions where it could spread uncontrolled.",
                "Shivering that stops, confusion, or slurred speech can indicate serious cold exposure — seek emergency help urgently."
            ),
            contraindications = listOf(
                "Do not rub frost-affected skin vigorously. Do not apply direct high heat to cold-numbed skin."
            ),
            keywords = listOf("cold", "warm", "hypothermia", "shelter", "signal", "whistle", "night", "exposure", "wet", "rain")
        ),
        KnowledgeRecord(
            id = "severe-bleeding-escalation",
            version = "0.1-sample",
            title = "Severe bleeding — call emergency services first",
            domain = "first-aid",
            severity = Severity.CRITICAL,
            sourceOrg = "SAMPLE — not yet sourced from NHS / Resuscitation Council UK",
            reviewStatus = ReviewStatus.SAMPLE_UNREVIEWED,
            steps = listOf(
                "Call 999 / 112 immediately. Say clearly that someone is bleeding heavily and give your location.",
                "Ask a bystander to call if you need both hands free. Do not delay calling to read on.",
                "Apply firm, steady pressure over the wound with a clean cloth or dressing.",
                "Keep pressure on until emergency services take over or you are able to hand over safely.",
                "Raise the injured limb if it is not suspected broken and pressure can be maintained.",
                "Keep the casualty warm and still while waiting. Monitor breathing."
            ),
            warnings = listOf(
                "This sample does not replace trained first-aid instruction. Follow the call handler's instructions.",
                "Do not remove an embedded object. Apply pressure around it, not on it."
            ),
            contraindications = listOf(
                "If the wound is to the neck or torso and pressure is not possible, follow the emergency call handler's instructions exactly."
            ),
            keywords = listOf("bleeding", "blood", "wound", "injured", "injury", "first aid", "severe", "pressure", "casualty")
        )
    )
}

/**
 * Deterministic keyword-overlap search over a fixed record list.
 * No network, no embeddings — scoring is fully explainable.
 */
object DeterministicSearch {

    /**
     * Searches [records] for [query], returning hits scored by keyword/title overlap,
     * sorted by descending score. Records with zero overlap are excluded.
     */
    fun search(query: String, records: List<KnowledgeRecord> = SampleKnowledge.records): List<KnowledgeHit> {
        val tokens = tokenize(query)
        if (tokens.isEmpty()) return emptyList()
        return records.mapNotNull { record ->
            val score = score(record, tokens)
            if (score <= 0) null else KnowledgeHit(record, score)
        }.sortedByDescending { it.score }
    }

    private fun score(record: KnowledgeRecord, tokens: List<String>): Int {
        var score = 0
        val titleTokens = tokenize(record.title)
        val keywordTokens = record.keywords.flatMap { tokenize(it) }.toSet()
        for (token in tokens) {
            if (token in titleTokens) score += 3
            if (token in keywordTokens) score += 2
            if (record.steps.any { tokenize(it).contains(token) }) score += 1
        }
        return score
    }

    private val stopWords = setOf(
        "a", "an", "the", "and", "or", "of", "to", "in", "on", "for",
        "is", "are", "i", "me", "my", "we", "you", "it", "help", "please", "what", "do", "how"
    )

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 && it !in stopWords }
}
