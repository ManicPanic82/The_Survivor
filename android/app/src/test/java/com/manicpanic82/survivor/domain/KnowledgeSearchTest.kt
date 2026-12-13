package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeSearchTest {

    @Test
    fun `search ranks bleeding record first for bleeding query`() {
        val hits = DeterministicSearch.search("someone is bleeding heavily")
        assertTrue("expected hits, got none", hits.isNotEmpty())
        assertEquals("severe-bleeding-escalation", hits.first().record.id)
    }

    @Test
    fun `search ranks lost-outdoors record first for lost query`() {
        val hits = DeterministicSearch.search("I am lost outdoors")
        assertTrue(hits.isNotEmpty())
        assertEquals("lost-outdoors-stop-and-call", hits.first().record.id)
    }

    @Test
    fun `hits are sorted by descending score`() {
        val hits = DeterministicSearch.search("warm signal help night cold")
        val scores = hits.map { it.score }
        assertEquals(scores.sortedByDescending { it }, scores)
    }

    @Test
    fun `sample hits are labelled unverified`() {
        val hits = DeterministicSearch.search("bleeding")
        assertTrue(hits.isNotEmpty())
        assertTrue(
            "sample hits must be flagged unverified",
            hits.all { it.isUnverified && it.isSample }
        )
        assertTrue(hits.all { it.record.reviewStatus == ReviewStatus.SAMPLE_UNREVIEWED })
    }

    @Test
    fun `unrelated query returns no hits`() {
        val hits = DeterministicSearch.search("quantum chromodynamics lecture notes")
        assertTrue("expected no hits but got $hits", hits.isEmpty())
    }
}
