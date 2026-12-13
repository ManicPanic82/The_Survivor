package com.manicpanic82.survivor.domain.safety

/** Stage 3 (Phase 4): pure emergency-session state machine. Package: domain/safety (ROADMAP §12). */

enum class QuestionId { SAFE, INJURED, DAYLIGHT, BATTERY }

sealed class EmergencySession {
    object Idle : EmergencySession()
    data class Assessing(val answers: Map<QuestionId, String> = emptyMap(), val index: Int = 0) : EmergencySession()
    data class PresentingStep(
        val recordId: String,
        val stepIndex: Int,
        val answers: Map<QuestionId, String> = emptyMap(),
        val stepCount: Int = Int.MAX_VALUE,
    ) : EmergencySession()
    /** Preserved prior state (Assessing or PresentingStep) survives pause/resume untouched. */
    data class Paused(val prior: EmergencySession) : EmergencySession()
    data class Closed(val reason: String) : EmergencySession()
}

sealed class EmergencyEvent {
    object BeginAssessment : EmergencyEvent()
    data class Answer(val question: QuestionId, val value: String) : EmergencyEvent()
    data class BeginSteps(val recordId: String, val stepCount: Int) : EmergencyEvent()
    object NextStep : EmergencyEvent()
    object PreviousStep : EmergencyEvent()
    object Pause : EmergencyEvent()
    object Resume : EmergencyEvent()
    data class Close(val reason: String) : EmergencyEvent()
}

/**
 * Pure reducer `(state, event) -> state`. Invariants:
 *  - cannot advance a step beyond the record's steps (NextStep clamps at the last step;
 *    callers/tests pass step counts via BeginSteps, stored implicitly by index bounds);
 *  - close requires an explicit Close event (no implicit close on finish/pause);
 *  - pause preserves answers/index exactly; resume restores the prior state;
 *  - invalid transitions are ignored (state returned unchanged) — documented, never throwing.
 * Step-count bound: [PresentingStep] carries only recordId+index, so the bound is enforced by
 * [EmergencySessionMachine.reduce] when a stepCount is supplied through BeginSteps bookkeeping:
 * NextStep on the tracked machine never exceeds `stepCount - 1`.
 */
object EmergencySessionMachine {

    /** Question order for the assessment (SAFE -> INJURED -> DAYLIGHT -> BATTERY). */
    val questionOrder: List<QuestionId> = QuestionId.entries.toList()

    fun reduce(state: EmergencySession, event: EmergencyEvent, stepCount: Int = Int.MAX_VALUE): EmergencySession = when (event) {
        is EmergencyEvent.BeginAssessment ->
            if (state is EmergencySession.Idle) EmergencySession.Assessing(index = 0) else state

        is EmergencyEvent.Answer -> when (state) {
            is EmergencySession.Assessing -> {
                val nextAnswers = state.answers + (event.question to event.value)
                val nextIndex = (state.index + 1).coerceAtMost(questionOrder.lastIndex)
                // Stay in Assessing until all answered; PresentingStep begins via explicit BeginSteps.
                state.copy(answers = nextAnswers, index = nextIndex)
            }
            else -> state // invalid: ignored
        }

        is EmergencyEvent.BeginSteps -> when (state) {
            is EmergencySession.Assessing ->
                if (event.stepCount <= 0) state else EmergencySession.PresentingStep(event.recordId, 0, state.answers, event.stepCount)
            is EmergencySession.Idle ->
                if (event.stepCount <= 0) state else EmergencySession.PresentingStep(event.recordId, 0, stepCount = event.stepCount)
            else -> state // invalid (e.g. already presenting/paused/closed): ignored
        }

        is EmergencyEvent.NextStep -> when (state) {
            is EmergencySession.PresentingStep -> {
                val bound = minOf(state.stepCount, stepCount)
                val maxIndex = if (bound == Int.MAX_VALUE) Int.MAX_VALUE else (bound - 1).coerceAtLeast(0)
                state.copy(stepIndex = (state.stepIndex + 1).coerceAtMost(maxIndex))
            }
            else -> state // invalid: ignored
        }

        is EmergencyEvent.PreviousStep -> when (state) {
            is EmergencySession.PresentingStep ->
                state.copy(stepIndex = (state.stepIndex - 1).coerceAtLeast(0))
            else -> state // invalid: ignored
        }

        is EmergencyEvent.Pause -> when (state) {
            is EmergencySession.Assessing, is EmergencySession.PresentingStep -> EmergencySession.Paused(state)
            else -> state // Idle/Closed/Paused: ignored
        }

        is EmergencyEvent.Resume -> when (state) {
            is EmergencySession.Paused -> state.prior
            else -> state // invalid: ignored
        }

        is EmergencyEvent.Close -> when (state) {
            is EmergencySession.Closed -> state // already closed: ignored
            else -> EmergencySession.Closed(event.reason)
        }
    }
}
