package com.manicpanic82.survivor.domain.safety

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencySessionTest {

    private fun reduce(s: EmergencySession, e: EmergencyEvent) = EmergencySessionMachine.reduce(s, e)

    @Test fun `assessment answers accumulate and index advances`() {
        var s: EmergencySession = reduce(EmergencySession.Idle, EmergencyEvent.BeginAssessment)
        assertTrue(s is EmergencySession.Assessing)
        s = reduce(s, EmergencyEvent.Answer(QuestionId.SAFE, "Yes"))
        s = reduce(s, EmergencyEvent.Answer(QuestionId.INJURED, "No injuries"))
        val a = s as EmergencySession.Assessing
        assertEquals("Yes", a.answers[QuestionId.SAFE])
        assertEquals("No injuries", a.answers[QuestionId.INJURED])
        assertEquals(2, a.index)
    }

    @Test fun `begin steps presents step zero with answers preserved`() {
        val assessing = EmergencySession.Assessing(answers = mapOf(QuestionId.SAFE to "Yes"), index = 1)
        val s = reduce(assessing, EmergencyEvent.BeginSteps("rec-1", stepCount = 3))
        val p = s as EmergencySession.PresentingStep
        assertEquals("rec-1", p.recordId)
        assertEquals(0, p.stepIndex)
        assertEquals("Yes", p.answers[QuestionId.SAFE])
    }

    @Test fun `next step cannot advance beyond step count`() {
        var s: EmergencySession = EmergencySession.PresentingStep("rec-1", 0, stepCount = 2)
        s = reduce(s, EmergencyEvent.NextStep)
        assertEquals(1, (s as EmergencySession.PresentingStep).stepIndex)
        s = reduce(s, EmergencyEvent.NextStep)
        s = reduce(s, EmergencyEvent.NextStep)
        assertEquals(1, (s as EmergencySession.PresentingStep).stepIndex)
    }

    @Test fun `previous step cannot go below zero`() {
        val s = reduce(EmergencySession.PresentingStep("r", 0, stepCount = 3), EmergencyEvent.PreviousStep)
        assertEquals(0, (s as EmergencySession.PresentingStep).stepIndex)
    }

    @Test fun `pause and resume preserve answers and progress`() {
        val assessing = EmergencySession.Assessing(answers = mapOf(QuestionId.SAFE to "No"), index = 2)
        val paused = reduce(assessing, EmergencyEvent.Pause)
        assertTrue(paused is EmergencySession.Paused)
        val resumed = reduce(paused, EmergencyEvent.Resume)
        assertEquals(assessing, resumed)

        val presenting = EmergencySession.PresentingStep("r", 1, mapOf(QuestionId.INJURED to "Yes"), stepCount = 4)
        assertEquals(presenting, reduce(reduce(presenting, EmergencyEvent.Pause), EmergencyEvent.Resume))
    }

    @Test fun `close is explicit and terminal`() {
        val closed = reduce(EmergencySession.PresentingStep("r", 0, stepCount = 2), EmergencyEvent.Close("user-finished"))
        assertEquals(EmergencySession.Closed("user-finished"), closed)
        // No event reopens a closed session.
        assertEquals(closed, reduce(closed, EmergencyEvent.Resume))
        assertEquals(closed, reduce(closed, EmergencyEvent.BeginAssessment))
        assertEquals(closed, reduce(closed, EmergencyEvent.NextStep))
    }

    @Test fun `invalid transitions are ignored`() {
        assertEquals(EmergencySession.Idle, reduce(EmergencySession.Idle, EmergencyEvent.NextStep))
        assertEquals(EmergencySession.Idle, reduce(EmergencySession.Idle, EmergencyEvent.Resume))
        assertEquals(EmergencySession.Idle, reduce(EmergencySession.Idle, EmergencyEvent.Pause))
        val assessing = EmergencySession.Assessing(index = 0)
        assertEquals(assessing, reduce(assessing, EmergencyEvent.NextStep))
        assertEquals(assessing, reduce(assessing, EmergencyEvent.BeginAssessment))
        val presenting = EmergencySession.PresentingStep("r", 0, stepCount = 2)
        assertEquals(presenting, reduce(presenting, EmergencyEvent.Answer(QuestionId.SAFE, "Yes")))
    }

    @Test fun `begin steps with zero steps is ignored`() {
        val assessing = EmergencySession.Assessing(index = 1)
        assertEquals(assessing, reduce(assessing, EmergencyEvent.BeginSteps("empty", stepCount = 0)))
    }
}
