package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.domain.quiz.session.QuizSession
import kotlin.time.Instant

sealed interface QuizRunEvent {
    data class Loaded(val session: QuizSession, val now: Instant) : QuizRunEvent

    /** The user leaves the finished card. What it repeats comes from its step. */
    data class CardDone(val now: Instant) : QuizRunEvent

    data class Continue(val now: Instant) : QuizRunEvent

    data object Finish : QuizRunEvent
}
