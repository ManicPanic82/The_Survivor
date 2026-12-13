package com.manicpanic82.survivor.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentClassifierTest {

    @Test fun `emergency keywords classify as Emergency`() {
        val r = IntentClassifier.classify("I am injured and bleeding")
        assertEquals(Intent.Emergency, r.intent)
        assertTrue(r.confidence >= 0.9f)
        assertEquals("emergency:injured", r.matchedRule)
    }

    @Test fun `help me now classifies as Emergency`() {
        assertEquals(Intent.Emergency, IntentClassifier.classify("Please help me now").intent)
    }

    @Test fun `lost classifies as Emergency over knowledge`() {
        assertEquals(Intent.Emergency, IntentClassifier.classify("I am lost, how to get back?").intent)
    }

    @Test fun `how to classifies as KnowledgeQuery`() {
        val r = IntentClassifier.classify("How to treat a sprain?")
        assertEquals(Intent.KnowledgeQuery, r.intent)
        assertEquals("knowledge:how to", r.matchedRule)
    }

    @Test fun `prepare checklist classifies as Preparedness`() {
        val r = IntentClassifier.classify("Help me prepare a checklist for a power cut")
        assertEquals(Intent.Preparedness, r.intent)
        assertTrue(r.matchedRule!!.startsWith("preparedness:"))
    }

    @Test fun `greeting classifies as Greeting`() {
        assertEquals(Intent.Greeting, IntentClassifier.classify("Hello").intent)
        assertEquals(Intent.Greeting, IntentClassifier.classify("good morning there").intent)
    }

    @Test fun `unmatched text falls back to Unknown with no rule`() {
        val r = IntentClassifier.classify("quantum chromodynamics lecture notes")
        assertEquals(Intent.Unknown, r.intent)
        assertNull(r.matchedRule)
    }

    @Test fun `empty text is Unknown`() {
        assertEquals(Intent.Unknown, IntentClassifier.classify("   ").intent)
    }
}
