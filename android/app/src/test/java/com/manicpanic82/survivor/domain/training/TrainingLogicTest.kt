package com.manicpanic82.survivor.domain.training

import com.manicpanic82.survivor.domain.SampleKnowledge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TrainingLogicTest {
    @Test fun `progress percent over seeded lessons`() {
        val lessons = LessonCatalog.lessons
        assertEquals(0, TrainingLogic.percent(emptySet(), lessons))
        assertEquals(25, TrainingLogic.percent(setOf(lessons[0].id), lessons))
        assertEquals(50, TrainingLogic.percent(lessons.take(2).map { it.id }.toSet(), lessons))
        assertEquals(100, TrainingLogic.percent(lessons.map { it.id }.toSet(), lessons))
        assertEquals(0, TrainingLogic.percent(setOf("x"), emptyList()))
    }

    @Test fun `progress object reports completion`() {
        val progress = TrainingProgress(setOf(LessonCatalog.lessons[0].id))
        assertTrue(progress.isComplete(LessonCatalog.lessons[0]))
        assertEquals(25, progress.percent())
    }

    @Test fun `csv round trip`() {
        assertEquals(emptySet<String>(), TrainingLogic.completedFromCsv(null))
        assertEquals(emptySet<String>(), TrainingLogic.completedFromCsv(""))
        assertEquals(emptySet<String>(), TrainingLogic.completedFromCsv("  "))
        assertEquals(setOf("a", "b"), TrainingLogic.completedFromCsv("a,b"))
        assertEquals(setOf("a", "b"), TrainingLogic.completedFromCsv("a, b ,a"))
        assertEquals("a,b", TrainingLogic.toCsv(setOf("b", "a")))
        assertEquals("", TrainingLogic.toCsv(emptySet()))
    }

    @Test fun `seeded lesson refs all exist in sample knowledge`() {
        val knownIds = SampleKnowledge.records.map { it.id }.toSet()
        val missing = TrainingLogic.missingRefs(LessonCatalog.lessons, knownIds)
        assertEquals(emptyList<String>(), missing)
        assertTrue(LessonCatalog.lessons.size >= 4)
        for (lesson in LessonCatalog.lessons) {
            assertTrue(lesson.title.isNotBlank())
            assertTrue(lesson.objective.isNotBlank())
            assertTrue(lesson.durationMin > 0)
            assertTrue(lesson.recordRefs.isNotEmpty())
        }
    }
}

class ReminderLogicTest {
    @Test fun `before 09-00 schedules today`() {
        val now = LocalDateTime.of(2026, 12, 13, 8, 0, 0)
        assertEquals(LocalDateTime.of(2026, 12, 13, 9, 0), ReminderLogic.nextReminderTime(now))
        val justBefore = LocalDateTime.of(2026, 12, 13, 8, 59, 59)
        assertEquals(LocalDateTime.of(2026, 12, 13, 9, 0), ReminderLogic.nextReminderTime(justBefore))
    }

    @Test fun `after 09-00 schedules tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 13, 10, 30, 0)
        assertEquals(LocalDateTime.of(2026, 12, 14, 9, 0), ReminderLogic.nextReminderTime(now))
    }

    @Test fun `exactly 09-00 rolls to tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 13, 9, 0, 0)
        assertEquals(LocalDateTime.of(2026, 12, 14, 9, 0), ReminderLogic.nextReminderTime(now))
    }

    @Test fun `custom hour and minute`() {
        val now = LocalDateTime.of(2026, 12, 13, 18, 0, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 13, 18, 30),
            ReminderLogic.nextReminderTime(now, hour = 18, minute = 30),
        )
        assertEquals(
            LocalDateTime.of(2026, 12, 14, 18, 30),
            ReminderLogic.nextReminderTime(LocalDateTime.of(2026, 12, 13, 18, 30), hour = 18, minute = 30),
        )
    }

    @Test fun `epoch conversion in UTC`() {
        val zone = ZoneId.of("UTC")
        // 2026-12-13T08:00:00Z -> 09:00Z same day (1h delay).
        val before = LocalDateTime.of(2026, 12, 13, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val expectedBefore = LocalDateTime.of(2026, 12, 13, 9, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedBefore, ReminderLogic.nextReminderEpochMs(before, zone))
        assertEquals(3_600_000L, ReminderLogic.initialDelayMs(before, zone))
        // 2026-12-13T09:00:00Z exactly -> tomorrow 09:00Z (24h delay).
        assertEquals(86_400_000L, ReminderLogic.initialDelayMs(expectedBefore, zone))
    }
}
