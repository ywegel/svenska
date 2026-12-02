package de.ywegel.svenska.ui.reworkedquiz.run

import de.ywegel.svenska.domain.quiz.session.QuizItem
import de.ywegel.svenska.domain.quiz.session.QuizSession
import kotlin.time.Instant

sealed interface QuizRunEvent {
    data class Loaded(val session: QuizSession, val now: Instant) : QuizRunEvent

    data class CardDone(val repeat: QuizItem?, val now: Instant) : QuizRunEvent

    data class Continue(val now: Instant) : QuizRunEvent

    data object Finish : QuizRunEvent
}
