package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pure encode/decode used for Room-backed emergency-session resume (situations.progress, v3). */
class SituationProgressTest {

    @Test
    fun roundTrip_preservesStepAndAnswers() {
        val answers = listOf("Yes", "No injuries", "Getting dark soon")
        val raw = SessionProgress.encode(3, answers)
        assertEquals(3 to answers, SessionProgress.decode(raw))
    }

    @Test
    fun roundTrip_emptyAnswers() {
        assertEquals(1 to emptyList<String>(), SessionProgress.decode(SessionProgress.encode(1, emptyList())))
    }

    @Test
    fun decode_rejectsCorruptOrMissing() {
        assertNull(SessionProgress.decode(null))
        assertNull(SessionProgress.decode(""))
        assertNull(SessionProgress.decode("not-a-number\u001FYes"))
    }
}
