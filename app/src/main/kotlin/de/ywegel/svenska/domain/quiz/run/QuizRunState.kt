package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.QuizStep

/** Where a quiz run is: loading, asking cards, taking a break or done. The UI draws one screen per state. */
sealed interface QuizRunState {
    data object Loading : QuizRunState

    data class Running(val session: QuizSession, val step: QuizStep, val stats: SessionStats) : QuizRunState

    /** "Continue or finish?" after about 25 cards. */
    data class Break(val session: QuizSession, val stats: SessionStats) : QuizRunState

    data class Summary(val stats: SessionStats) : QuizRunState
}

