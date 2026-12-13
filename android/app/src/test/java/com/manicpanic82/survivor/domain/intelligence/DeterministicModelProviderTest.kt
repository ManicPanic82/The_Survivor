package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.DeterministicAssistant
import com.manicpanic82.survivor.domain.DeterministicSearch
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeterministicModelProviderTest {

    @Test fun `emits labelled text then Completed`() = runTest {
        val out = DeterministicModelProvider().generate(ModelRequest("I am lost outdoors")).toList()
        assertTrue(out.first() is ModelChunk.TextDelta)
        assertTrue((out.first() as ModelChunk.TextDelta).text.contains(DeterministicAssistant.NO_MODEL_LABEL))
        assertEquals(ModelChunk.Completed("stop"), out.last())
    }

    @Test fun `no-hit fallback is safe and directs to emergency services without invented steps`() = runTest {
        val out = DeterministicModelProvider { emptyList() }.generate(ModelRequest("underwater basket weaving")).toList()
        val text = out.filterIsInstance<ModelChunk.TextDelta>().joinToString("") { it.text }
        assertTrue(text.contains(DeterministicAssistant.NO_MODEL_LABEL))
        assertTrue(text.contains("999"))
        assertTrue(text.contains("library", ignoreCase = true))
        // No step-like numbered instructions are invented on the no-hit path.
        assertTrue(!Regex("""\n\s*1\.\s""").containsMatchIn(text))
    }

    @Test fun `uses only hit steps verbatim`() = runTest {
        val hits = DeterministicSearch.search("lost outdoors")
        val out = DeterministicModelProvider().generate(ModelRequest("lost outdoors")).toList()
        val text = out.filterIsInstance<ModelChunk.TextDelta>().joinToString("") { it.text }
        for (step in hits.first().record.steps) {
            assertTrue("provider text must contain hit step verbatim: $step", text.contains(step))
        }
    }

    @Test fun `descriptor honestly reports no structured output`() {
        val d = DeterministicModelProvider().descriptor
        assertEquals("deterministic-offline", d.id)
        assertTrue(!d.supportsStructuredOutput)
    }
}
