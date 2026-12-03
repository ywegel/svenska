package de.ywegel.svenska.ui.reworkedquiz.answer

import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.step.FormsCheck
import de.ywegel.svenska.domain.quiz.step.TranslationCheck

/** The answer field of a checked translation. A typo stays marked after an override, its letters were still off. */
fun TranslationCheck.toAnswered(): AnswerFieldState.Answered {
    val typo = verdict as? AnswerVerdict.Typo
    return AnswerFieldState.Answered(
        rating = rating,
        note = when {
            override != null -> RatingNote.OVERRIDDEN
            typo != null -> RatingNote.TYPO
            else -> null
        },
        marks = typo?.alignment,
    )
}

/** The answer field of checked forms. Forms don't tolerate typos, so there is nothing to mark. */
fun FormsCheck.toAnswered() = AnswerFieldState.Answered(
    rating = rating,
    note = RatingNote.OVERRIDDEN.takeIf { override != null },
    marks = null,
)

/** All typed forms in one line, e.g. "en · nycklar". Parts left blank are left out. */
val FormsCheck.answerLine: String
    get() = answeredParts.filter { it.isNotBlank() }.joinToString(" · ")
