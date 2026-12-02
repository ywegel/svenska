package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.compare.AnswerChecker
import de.ywegel.svenska.domain.quiz.compare.check
import de.ywegel.svenska.domain.quiz.formsQuestion
import de.ywegel.svenska.domain.quiz.session.QuizItem
import de.ywegel.svenska.domain.words.withAffixes
import kotlin.time.Instant

fun QuizStep.on(event: QuizStepEvent, checker: AnswerChecker): QuizStep? = when (event) {
    is QuizStepEvent.CheckTranslation ->
        (this as? QuizStep.TranslationAsked)?.checkTranslation(event.typed, event.now, checker)
    is QuizStepEvent.CheckForms -> (this as? QuizStep.FormsAsked)?.checkForms(event.typed, event.now)
    is QuizStepEvent.RevealAnswer -> (this as? QuizStep.TranslationAsked)?.checkTranslation("", event.now, checker)
    is QuizStepEvent.RevealForms -> (this as? QuizStep.FormsAsked)?.let { it.checkForms(it.emptyForms(), event.now) }
    is QuizStepEvent.Override -> overridden(event.override)
    QuizStepEvent.UndoOverride -> overridden(null)
}

private fun QuizStep.TranslationAsked.checkTranslation(typed: String, now: Instant, checker: AnswerChecker): QuizStep {
    val expected = when (question) {
        is TranslationQuestion.SvDe -> vocabulary.translation
        is TranslationQuestion.DeSv -> vocabulary.withAffixes()
    }
    if (question is TranslationQuestion.DeSv &&
        question.rejectedSynonym == null &&
        checker.isOtherWordWithSameTranslation(typed, expected, vocabulary.translation)
    ) {
        return copy(question = question.copy(rejectedSynonym = typed))
    }

    val check = TranslationCheck(
        question = question,
        typed = typed,
        verdict = checker.check(typed, expected),
        override = null,
        shownAt = shownAt,
        checkedAt = now,
    )
    val formsQuestion = (question as? TranslationQuestion.DeSv)?.formsQuestion
    return if (formsQuestion != null) {
        QuizStep.FormsAsked(vocabulary, formsQuestion, translation = check, shownAt = now)
    } else {
        QuizStep.TranslationAnswered(vocabulary, check)
    }
}

private fun QuizStep.FormsAsked.checkForms(typed: TypedForms, now: Instant): QuizStep {
    val check = FormsCheck(
        typed = typed,
        verdict = question.check(typed.gender, typed.forms),
        override = null,
        shownAt = shownAt,
        checkedAt = now,
    )
    return QuizStep.FormsAnswered(vocabulary, translation, check)
}

private fun QuizStep.overridden(next: RatingOverride?): QuizStep? = when (this) {
    is QuizStep.TranslationAnswered -> check.withOverride(next)?.let { copy(check = it) }
    is QuizStep.FormsAsked -> translation?.withOverride(next)?.let { copy(translation = it) }
    is QuizStep.FormsAnswered -> check.withOverride(next)?.let { copy(check = it) }
    is QuizStep.WordIntro, is QuizStep.FormsIntro, is QuizStep.TranslationAsked -> null
}

private fun QuizStep.FormsAsked.emptyForms() = TypedForms(gender = null, forms = question.forms.map { "" })

/** The step a [de.ywegel.svenska.domain.quiz.session.QuizItem] starts with. */
internal fun QuizItem.firstStep(shownAt: Instant): QuizStep = when (this) {
    is QuizItem.WordIntro -> QuizStep.WordIntro(vocabulary)
    is QuizItem.FormsIntro -> QuizStep.FormsIntro(vocabulary)
    // TODO: Load the streak that unlocks the forms, null hides it for now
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
