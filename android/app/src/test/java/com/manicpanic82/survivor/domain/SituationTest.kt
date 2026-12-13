package com.manicpanic82.survivor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SituationTest {

    @Test
    fun `situation lifecycle allows pause resume and close but not reopen`() {
        val s = Situation(id = "s1", state = SituationState.ACTIVE, createdAt = 1L)
        assertTrue(s.transitionTo(SituationState.PAUSED))
        assertEquals(SituationState.PAUSED, s.state)
        assertTrue(s.transitionTo(SituationState.ACTIVE))
        assertTrue(s.transitionTo(SituationState.CLOSED))
        assertFalse(s.transitionTo(SituationState.ACTIVE))
        assertEquals(SituationState.CLOSED, s.state)
    }

    @Test
    fun `task lifecycle follows proposed to in-progress to completed`() {
        val t = SituationTask(id = "t1", title = "Call for help", state = TaskState.PROPOSED)
        assertFalse(t.transitionTo(TaskState.COMPLETED))
        assertTrue(t.transitionTo(TaskState.IN_PROGRESS))
        assertTrue(t.transitionTo(TaskState.COMPLETED))
        assertFalse(t.transitionTo(TaskState.IN_PROGRESS))
        assertEquals(TaskState.COMPLETED, t.state)
    }

    @Test
    fun `task can fail and be reproposed`() {
        val t = SituationTask(id = "t1", title = "Signal", state = TaskState.IN_PROGRESS)
        assertTrue(t.transitionTo(TaskState.FAILED))
        assertTrue(t.transitionTo(TaskState.PROPOSED))
        assertEquals(TaskState.PROPOSED, t.state)
    }

    @Test
    fun `unverified task can be verified or failed`() {
        val t = SituationTask(id = "t1", title = "Check", state = TaskState.IN_PROGRESS)
        assertTrue(t.transitionTo(TaskState.UNVERIFIED))
        assertTrue(t.transitionTo(TaskState.COMPLETED))

        val t2 = SituationTask(id = "t2", title = "Check", state = TaskState.IN_PROGRESS)
        t2.transitionTo(TaskState.UNVERIFIED)
        assertTrue(t2.transitionTo(TaskState.FAILED))
    }

    @Test
    fun `only one active situation may be created`() {
        val first = SituationRules.createActiveIfNone(emptyList(), "s1", 1L, "Lost")
        assertNotNull(first)
        val list = listOf(first!!)
        val second = SituationRules.createActiveIfNone(list, "s2", 2L, "Other")
        assertNull("second ACTIVE creation must be refused", second)
    }

    @Test
    fun `closed situation frees the active slot`() {
        val first = Situation(id = "s1", state = SituationState.ACTIVE, createdAt = 1L)
        first.transitionTo(SituationState.CLOSED)
        val second = SituationRules.createActiveIfNone(listOf(first), "s2", 2L, "New")
        assertNotNull(second)
        assertEquals("s2", SituationRules.activeOrNull(listOf(first, second!!))?.id)
    }
}
