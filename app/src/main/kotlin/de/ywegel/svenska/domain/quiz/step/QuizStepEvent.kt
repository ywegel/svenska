package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.domain.quiz.RatingOverride
import kotlin.time.Instant

sealed interface QuizStepEvent {
    data class CheckTranslation(val typed: String, val now: Instant) : QuizStepEvent

    data class CheckForms(val typed: TypedForms, val now: Instant) : QuizStepEvent

    data class RevealAnswer(val now: Instant) : QuizStepEvent

    data class RevealForms(val now: Instant) : QuizStepEvent

    // With translation and forms, both can be overridden separately: the translation until the forms are checked, then the forms
    data class Override(val override: RatingOverride) : QuizStepEvent

    data object UndoOverride : QuizStepEvent
}
