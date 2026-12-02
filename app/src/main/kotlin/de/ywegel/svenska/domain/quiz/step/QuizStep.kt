package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.compare.FormsVerdict
import de.ywegel.svenska.domain.quiz.toRating
import one.felsen.fsrskt.fsrs6.FsrsRating
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * One step of a card, e.g. its question or its result. The UI draws one screen per step.
 *
 * The text being typed is not part of a step. It only matters once it is checked, so the check event carries it.
 */
sealed interface QuizStep {
    val vocabulary: Vocabulary

    data class WordIntro(override val vocabulary: Vocabulary) : QuizStep

    data class FormsIntro(override val vocabulary: Vocabulary) : QuizStep

    /**
     * Type the translation.
     *
     * @property shownAt If the user fails and has to retry, we keep the duration of all tries.
     */
    data class TranslationAsked(
        override val vocabulary: Vocabulary,
        val question: TranslationQuestion,
        val shownAt: Instant,
    ) : QuizStep

    /** The result of a translation card without forms. With forms, the next step is [FormsAsked]. */
    data class TranslationAnswered(
        override val vocabulary: Vocabulary,
        val question: TranslationQuestion,
        val check: TranslationCheck,
    ) : QuizStep

    /**
     * Type the forms.
     *
     * @property translation The answered DeSv word when it was asked right before, `null` if only the forms are asked. Its
     * rating can still be overridden here.
     */
    data class FormsAsked(
        override val vocabulary: Vocabulary,
        val question: FormsQuestion,
        val translation: TranslationCheck?,
        val shownAt: Instant,
    ) : QuizStep

    /** The result of the forms. The [translation] only shows its final rating, just the forms can be overridden. */
    data class FormsAnswered(
        override val vocabulary: Vocabulary,
        val translation: TranslationCheck?,
        val check: FormsCheck,
    ) : QuizStep
}

/** A checked translation with all a review of its facet needs. "Show answer" is an empty [typed] that is wrong. */
data class TranslationCheck(
    val direction: QuizTranslationDirection,
    val typed: String,
    val verdict: AnswerVerdict,
    val override: RatingOverride?,
    val shownAt: Instant,
    val checkedAt: Instant,
) {
    val rating: FsrsRating get() = override?.rating ?: verdict.toRating(direction)
    val duration: Duration get() = reviewDuration(shownAt, checkedAt)
}

/**
 * The typed forms, in the shape [FormsQuestion.check] takes.
 *
 * @property gender `null` if none was picked or none is asked.
 * @property forms One entry per field, in the order of [FormsQuestion.forms].
 */
data class TypedForms(val gender: Gender?, val forms: List<String>)

/** Checked forms with all a review of the forms card needs. "Show forms" is empty [typed] forms that are wrong. */
data class FormsCheck(
    val typed: TypedForms,
    val verdict: FormsVerdict,
    val override: RatingOverride?,
    val shownAt: Instant,
    val checkedAt: Instant,
) {
    val rating: FsrsRating get() = override?.rating ?: verdict.toRating()
    val duration: Duration get() = reviewDuration(shownAt, checkedAt)
}

// A pause in the middle of a question, e.g. with the phone put away, would otherwise count as thinking time
private val MAX_REVIEW_DURATION = 60.seconds

private fun reviewDuration(shownAt: Instant, checkedAt: Instant): Duration =
    minOf(checkedAt - shownAt, MAX_REVIEW_DURATION)

