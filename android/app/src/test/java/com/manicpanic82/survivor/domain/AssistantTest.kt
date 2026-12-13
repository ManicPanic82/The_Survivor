package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantTest {

    @Test
    fun `answer from hits contains provenance refs and no-model label`() {
        val hits = DeterministicSearch.search("lost outdoors")
        val reply = DeterministicAssistant.answer("lost outdoors", hits)
        assertTrue(reply.message.contains(DeterministicAssistant.NO_MODEL_LABEL))
        assertTrue(reply.hasNoModel)
        assertTrue("expected provenance refs", reply.provenance.isNotEmpty())
        assertTrue(
            "provenance must carry record id@version: ${reply.provenance}",
            reply.provenance.all { it.contains("@") && it.contains("SAMPLE") }
        )
        assertTrue(reply.message.contains("999"))
    }

    @Test
    fun `answer composes strictly from hit steps`() {
        val hits = DeterministicSearch.search("bleeding")
        val reply = DeterministicAssistant.answer("bleeding", hits)
        val record = hits.first().record
        for (step in record.steps) {
            assertTrue("reply must contain step verbatim: $step", reply.message.contains(step))
        }
    }

    @Test
    fun `sample hits flag the reply as sample`() {
        val hits = DeterministicSearch.search("lost outdoors")
        val reply = DeterministicAssistant.answer("lost outdoors", hits)
        assertTrue(reply.isSample)
        assertTrue(reply.message.contains(DeterministicAssistant.SAMPLE_LABEL))
    }

    @Test
    fun `empty hits produce safe fallback directing to emergency services`() {
        val reply = DeterministicAssistant.answer("something entirely unrelated", emptyList())
        assertTrue(reply.message.contains("999"))
        assertTrue(reply.provenance.isEmpty())
        assertTrue(reply.hasNoModel)
    }

    @Test
    fun `requireModel returns NoModelAvailable failure`() {
        val result = DeterministicAssistant.requireModel()
        assertTrue(result is AppResult.Failure)
        assertEquals(DomainError.NoModelAvailable, (result as AppResult.Failure).error)
    }
}
