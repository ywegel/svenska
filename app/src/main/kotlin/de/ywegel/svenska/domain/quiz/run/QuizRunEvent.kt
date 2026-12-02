package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.QuizStepEvent
import kotlin.time.Instant

sealed interface QuizRunEvent {
    data class Loaded(val session: QuizSession, val now: Instant) : QuizRunEvent

    /** Something within the current card, e.g. a check or an override. */
    data class Step(val event: QuizStepEvent) : QuizRunEvent

    /** The user leaves the finished card. What it repeats comes from its step. */
    data class CardDone(val now: Instant) : QuizRunEvent

    data class Continue(val now: Instant) : QuizRunEvent

    data object Finish : QuizRunEvent
}
