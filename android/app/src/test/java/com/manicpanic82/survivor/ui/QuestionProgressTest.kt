package com.manicpanic82.survivor.ui

import com.manicpanic82.survivor.ui.QuestionProgressSegment.ANSWERED
import com.manicpanic82.survivor.ui.QuestionProgressSegment.CURRENT
import com.manicpanic82.survivor.ui.QuestionProgressSegment.UPCOMING
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionProgressTest {

    @Test
    fun `first question is current and the rest upcoming`() {
        assertEquals(
            listOf(CURRENT, UPCOMING, UPCOMING, UPCOMING),
            QuestionProgress.segments(total = 4, currentIndex = 0),
        )
    }

    @Test
    fun `middle question marks earlier ones answered`() {
        assertEquals(
            listOf(ANSWERED, ANSWERED, CURRENT, UPCOMING),
            QuestionProgress.segments(total = 4, currentIndex = 2),
        )
    }

    @Test
    fun `last question marks all earlier ones answered`() {
        assertEquals(
            listOf(ANSWERED, ANSWERED, ANSWERED, CURRENT),
            QuestionProgress.segments(total = 4, currentIndex = 3),
        )
    }

    @Test
    fun `completed questionnaire has no current segment`() {
        assertEquals(
            listOf(ANSWERED, ANSWERED, ANSWERED, ANSWERED),
            QuestionProgress.segments(total = 4, currentIndex = 4),
        )
        // An out-of-range index is clamped: never an invented current segment.
        assertEquals(
            listOf(ANSWERED, ANSWERED, ANSWERED, ANSWERED),
            QuestionProgress.segments(total = 4, currentIndex = 9),
        )
    }

    @Test
    fun `negative index is treated as the first question`() {
        assertEquals(
            listOf(CURRENT, UPCOMING),
            QuestionProgress.segments(total = 2, currentIndex = -3),
        )
    }

    @Test
    fun `empty or invalid totals produce no segments`() {
        assertEquals(emptyList<QuestionProgressSegment>(), QuestionProgress.segments(total = 0, currentIndex = 0))
        assertEquals(emptyList<QuestionProgressSegment>(), QuestionProgress.segments(total = -1, currentIndex = 0))
    }

    @Test
    fun `exactly one segment is current while the questionnaire is in progress`() {
        for (index in 0 until 4) {
            assertEquals(1, QuestionProgress.segments(total = 4, currentIndex = index).count { it == CURRENT })
        }
    }
}
