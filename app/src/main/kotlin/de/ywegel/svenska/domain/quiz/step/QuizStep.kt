package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.domain.quiz.session.QuizItem
import kotlin.time.Instant

/** One step of a card, e.g. its question or its result. The UI draws one screen per step. */
sealed interface QuizStep {
    data object Dummy : QuizStep
}

/** The step a [QuizItem] starts with. */
@Suppress("UnusedParameter")
internal fun QuizItem.firstStep(shownAt: Instant): QuizStep = QuizStep.Dummy
