package de.ywegel.svenska.ui.reworkedquiz.run

import de.ywegel.svenska.domain.quiz.session.QuizItem
import kotlin.time.Instant

/** One screen of a card. Each case is one screen, so the QuizRunScreen picks it with one `when`. */
sealed interface QuizStep {
    data object Dummy : QuizStep
}

@Suppress("UnusedParameter")
/** The screen a [QuizItem] starts with. */
internal fun QuizItem.firstStep(shownAt: Instant): QuizStep = QuizStep.Dummy
