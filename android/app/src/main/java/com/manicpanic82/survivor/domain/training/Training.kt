package com.manicpanic82.survivor.domain.training

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** One progressive lesson (ROADMAP Phase 11). Content is pointers to SAMPLE records — watermark stays. */
data class Lesson(
    val id: String,
    val title: String,
    val objective: String,
    val recordRefs: List<String>,
    val durationMin: Int,
)

/**
 * Seeded lessons derived from existing SAMPLE knowledge topics. Every [Lesson.recordRefs]
 * entry must exist in SampleKnowledge (enforced by unit test) — lessons add no new
 * unreviewed guidance of their own, they point at the watermarked records.
 */
object LessonCatalog {
    val lessons: List<Lesson> = listOf(
        Lesson(
            id = "lesson-lost-outdoors",
            title = "Lost outdoors — stop, think, signal",
            objective = "Practise the stop-and-call routine: stop walking, assess, call 999/112 if you can, and make yourself visible or audible.",
            recordRefs = listOf("lost-outdoors-stop-and-call"),
            durationMin = 10,
        ),
        Lesson(
            id = "lesson-warmth-shelter",
            title = "Warmth and shelter basics",
            objective = "Learn how dry layers, wind shelter and small food/drink help you stay warm while waiting for help.",
            recordRefs = listOf("keep-warm-and-signal"),
            durationMin = 10,
        ),
        Lesson(
            id = "lesson-power-cut",
            title = "Power cut preparation",
            objective = "Check the household power-cut list: torch not candles, fridge closed, phone battery conserved, neighbours checked.",
            recordRefs = listOf("power-cut-checklist"),
            durationMin = 10,
        ),
        Lesson(
            id = "lesson-signalling",
            title = "Signalling basics",
            objective = "Practise signalling at regular intervals (three whistle blasts or torch flashes, pause, repeat) and staying in place once help is coming.",
            recordRefs = listOf("keep-warm-and-signal", "lost-outdoors-stop-and-call"),
            durationMin = 5,
        ),
    )

    fun byId(id: String): Lesson? = lessons.firstOrNull { it.id == id }
}

/** Pure training progress: which lessons are complete and how far through the set that is. */
data class TrainingProgress(val completedIds: Set<String> = emptySet()) {
    fun isComplete(lesson: Lesson): Boolean = lesson.id in completedIds

    /** Completion percentage over [lessons] (0..100, integer). Empty lesson list -> 0. */
    fun percent(lessons: List<Lesson> = LessonCatalog.lessons): Int =
        TrainingLogic.percent(completedIds, lessons)
}

object TrainingLogic {
    fun percent(completedIds: Set<String>, lessons: List<Lesson>): Int {
        if (lessons.isEmpty()) return 0
        val done = lessons.count { it.id in completedIds }
        return ((done.toDouble() / lessons.size.toDouble()) * 100.0).toInt()
    }

    /** Parse the persisted CSV form ("id1,id2"); blank/null -> empty, duplicates collapsed, order stable. */
    fun completedFromCsv(csv: String?): Set<String> {
        if (csv.isNullOrBlank()) return emptySet()
        return csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun toCsv(completedIds: Set<String>): String = completedIds.sorted().joinToString(",")

    /** Lesson refs that do not resolve in [knownRecordIds] — must be empty for the seeded catalog. */
    fun missingRefs(lessons: List<Lesson>, knownRecordIds: Set<String>): List<String> =
        lessons.flatMap { it.recordRefs }.filter { it !in knownRecordIds }.distinct()
}

/**
 * Pure daily-reminder scheduling (ROADMAP Phase 11, opt-in only).
 * The next reminder is the next local [hour]:[minute] strictly after `now`;
 * a `now` exactly at the reminder time counts as already due today and
 * rolls to tomorrow.
 */
object ReminderLogic {
    const val DEFAULT_HOUR = 9
    const val DEFAULT_MINUTE = 0

    fun nextReminderTime(
        now: LocalDateTime,
        hour: Int = DEFAULT_HOUR,
        minute: Int = DEFAULT_MINUTE,
    ): LocalDateTime {
        val candidate = now.toLocalDate().atTime(hour, minute)
        return if (candidate.isAfter(now)) candidate else candidate.plusDays(1)
    }

    fun nextReminderEpochMs(
        nowEpochMs: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        hour: Int = DEFAULT_HOUR,
        minute: Int = DEFAULT_MINUTE,
    ): Long {
        val nowLocal = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowEpochMs), zone)
        return nextReminderTime(nowLocal, hour, minute).atZone(zone).toInstant().toEpochMilli()
    }

    /** Milliseconds from [nowEpochMs] until the next reminder (for WorkManager initial delay). */
    fun initialDelayMs(nowEpochMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        (nextReminderEpochMs(nowEpochMs, zone) - nowEpochMs).coerceAtLeast(0L)
}
