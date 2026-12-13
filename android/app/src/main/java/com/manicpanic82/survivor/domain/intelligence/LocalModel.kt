package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.DeterministicAssistant
import com.manicpanic82.survivor.domain.DeterministicSearch
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.KnowledgeHit
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.yield

/**
 * Stage 3 (ROADMAP Phase 3 / ADR-0003): provider-neutral local model port.
 * Package choice: `domain/intelligence` per plan §2 + ROADMAP §12 target tree
 * (domain/intelligence = Intent/Context, Planner, Specialist Router, Provenance).
 * No Room/Android imports: contract first, real engine only via spike S1 (docs/SPIKES.md).
 */
data class ModelCapability(
    val id: String,
    val languages: List<String> = listOf("en"),
    val supportsStructuredOutput: Boolean = false,
    val maxContextTokens: Int? = null,
)

data class ModelRequest(
    val prompt: String,
    val contextRefs: List<String> = emptyList(),
    val maxTokens: Int? = 1024,
    val temperature: Float? = null,
)

sealed interface ModelChunk {
    data class TextDelta(val text: String) : ModelChunk
    data class Completed(val finishReason: String = "stop") : ModelChunk
    data class Failed(val error: DomainError) : ModelChunk
}

interface LocalModelProvider {
    val descriptor: ModelCapability
    /** Cancellable by collection cancellation; providers must check cooperatively between chunks. */
    fun generate(req: ModelRequest): Flow<ModelChunk>
}

/** First-class explicit-unavailable provider (never a fake success). */
class NoModelProvider(
    override val descriptor: ModelCapability = ModelCapability(id = "none", supportsStructuredOutput = false),
) : LocalModelProvider {
    override fun generate(req: ModelRequest): Flow<ModelChunk> = flow {
        currentCoroutineContext().ensureActive()
        emit(ModelChunk.Failed(DomainError.NoModelAvailable))
    }
}

/**
 * Deterministic fallback wrapping [DeterministicAssistant]: emits labelled
 * "Offline guidance — no AI model" text strictly from retrieved hits, then Completed.
 * Empty/no-hit queries emit a safe fallback directing to 999/112 + Emergency/library —
 * never invented steps.
 */
class DeterministicModelProvider(
    private val hitsProvider: (String) -> List<KnowledgeHit> = { q -> DeterministicSearch.search(q) },
) : LocalModelProvider {
    override val descriptor: ModelCapability = ModelCapability(
        id = "deterministic-offline", languages = listOf("en"), supportsStructuredOutput = false, maxContextTokens = null,
    )

    override fun generate(req: ModelRequest): Flow<ModelChunk> = flow {
        val label = DeterministicAssistant.NO_MODEL_LABEL
        val hits = hitsProvider(req.prompt)
        val text = if (hits.isEmpty()) {
            "$label\nI could not find matching stored guidance for \"${req.prompt}\". " +
                "If this is an emergency, call 999 / 112 now. " +
                "Otherwise, try different words, open the Emergency screen, or browse the stored guidance library."
        } else {
            val reply = DeterministicAssistant.answer(req.prompt, hits)
            if (reply.message.contains(label)) reply.message else "$label\n${reply.message}"
        }
        currentCoroutineContext().ensureActive()
        emit(ModelChunk.TextDelta(text))
        currentCoroutineContext().ensureActive()
        emit(ModelChunk.Completed("stop"))
    }
}

/**
 * Test fake: configurable chunk list (or failure), records emitted chunks, and cooperatively
 * checks coroutine cancellation between chunks (`ensureActive` + `yield`), so a cancelled
 * collection stops emission instead of draining the whole list.
 */
class FakeModelProvider(
    chunks: List<ModelChunk> = listOf(
        ModelChunk.TextDelta("hello "), ModelChunk.TextDelta("world"), ModelChunk.Completed("stop"),
    ),
    failure: DomainError? = null,
    private val delayBetweenMs: Long = 0L,
    override val descriptor: ModelCapability = ModelCapability(id = "fake", supportsStructuredOutput = true, maxContextTokens = 4096),
) : LocalModelProvider {
    private val configured: List<ModelChunk> = failure?.let { listOf(ModelChunk.Failed(it)) } ?: chunks
    val emitted: MutableList<ModelChunk> = mutableListOf()

    override fun generate(req: ModelRequest): Flow<ModelChunk> = flow {
        for (chunk in configured) {
            currentCoroutineContext().ensureActive()
            emitted.add(chunk)
            emit(chunk)
            if (delayBetweenMs > 0) kotlinx.coroutines.delay(delayBetweenMs) else yield()
        }
    }

    companion object {
        fun failing(error: DomainError = DomainError.NoModelAvailable): FakeModelProvider = FakeModelProvider(failure = error)
    }
}
