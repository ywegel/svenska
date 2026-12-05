package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.QuizStep

/** Where a quiz run is: loading, asking cards, taking a break or done. The UI draws one screen per state. */
sealed interface QuizRunState {
    data object Loading : QuizRunState

    data class Running(val session: QuizSession, val step: QuizStep, val stats: SessionStats) : QuizRunState {
        /** The open items that stay due if the run is left now. Leaving saves a shown result, so its card is done. */
        val stillDueWhenLeft: Int
            get() = session.remainingCount - if (step.isResult) 1 else 0

        // The forms question saves only the translation above it, the forms stay due. An intro's card is still to come.
        private val QuizStep.isResult: Boolean
            get() = when (this) {
                is QuizStep.TranslationAnswered, is QuizStep.FormsAnswered -> true
                is QuizStep.WordIntro, is QuizStep.FormsIntro, is QuizStep.TranslationAsked, is QuizStep.FormsAsked ->
                    false
            }
    }

    /** "Continue or finish?" after about 25 cards. */
    data class Break(val session: QuizSession, val stats: SessionStats) : QuizRunState

    data class Summary(val stats: SessionStats) : QuizRunState
}

