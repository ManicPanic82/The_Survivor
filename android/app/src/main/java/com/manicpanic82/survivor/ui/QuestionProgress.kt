package com.manicpanic82.survivor.ui

/**
 * Visual state of one segment in the compact assessment progress indicator.
 * Answered and upcoming are quiet; the current question is the strongest mark.
 */
internal enum class QuestionProgressSegment { ANSWERED, CURRENT, UPCOMING }

/**
 * Segment states for the "Question n of m" indicator. Pure and UI-free so the
 * meaning of the indicator is JVM unit-tested without Compose.
 *
 * [currentIndex] is 0-based. Indices before it are ANSWERED, the index itself is
 * CURRENT, and later indices are UPCOMING. A completed questionnaire
 * ([currentIndex] >= [total]) shows every segment ANSWERED. [total] <= 0 yields
 * no segments and a negative index is treated as the first question.
 */
internal object QuestionProgress {

    fun segments(total: Int, currentIndex: Int): List<QuestionProgressSegment> {
        if (total <= 0) return emptyList()
        val current = currentIndex.coerceIn(0, total)
        return List(total) { index ->
            when {
                index < current -> QuestionProgressSegment.ANSWERED
                index == current -> QuestionProgressSegment.CURRENT
                else -> QuestionProgressSegment.UPCOMING
            }
        }
    }
}
