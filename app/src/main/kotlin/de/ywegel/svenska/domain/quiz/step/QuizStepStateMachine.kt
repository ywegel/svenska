package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.domain.quiz.formsQuestion
import de.ywegel.svenska.domain.quiz.session.QuizItem
import kotlin.time.Instant

fun QuizStep.on(event: QuizStepEvent): QuizStep? = when (event) {

}

/** The step a [de.ywegel.svenska.domain.quiz.session.QuizItem] starts with. */
internal fun QuizItem.firstStep(shownAt: Instant): QuizStep = when (this) {
    is QuizItem.WordIntro -> QuizStep.WordIntro(vocabulary)
    is QuizItem.FormsIntro -> QuizStep.FormsIntro(vocabulary)
    is QuizItem.SvDe -> QuizStep.TranslationAsked(vocabulary, TranslationQuestion.SvDe(rightInARow = null), shownAt)
    // Forms that can't be asked any more, e.g. after an edit flagged them, stay due instead of failing the card
    is QuizItem.DeSv -> QuizStep.TranslationAsked(
        vocabulary = vocabulary,
        question = TranslationQuestion.DeSv(formsQuestion = if (withForms) vocabulary.formsQuestion() else null),
        shownAt = shownAt,
    )

    is QuizItem.Forms -> QuizStep.FormsAsked(
        vocabulary = vocabulary,
        question = checkNotNull(vocabulary.formsQuestion()) { "Forms card of ${vocabulary.id} can't be asked" },
        translation = null,
        shownAt = shownAt,
    )
}