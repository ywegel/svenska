package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.availableOverride
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.compare.FormsVerdict
import de.ywegel.svenska.domain.quiz.toRating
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
    data class TranslationAnswered(override val vocabulary: Vocabulary, val check: TranslationCheck) : QuizStep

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

/** A checked translation with all a review of its facet needs. "Reveal answer" is an empty [typed] that is wrong. */
data class TranslationCheck(
    val question: TranslationQuestion,
    val typed: String,
    val verdict: AnswerVerdict,
    val override: RatingOverride?,
    val shownAt: Instant,
    val checkedAt: Instant,
) {
    private val autoRating get() = verdict.toRating(question.direction)
    val rating get() = override?.rating ?: autoRating
    val availableOverride get() = autoRating.availableOverride(override)
    val duration: Duration get() = reviewDuration(shownAt, checkedAt)

    /** `null` if this check doesn't take [next]. `null` as [next] undoes the override. */
    fun withOverride(next: RatingOverride?): TranslationCheck? =
        takeIf { if (next == null) override != null else next == availableOverride }?.copy(override = next)
}

/**
 * The typed forms, in the shape [FormsQuestion.check] takes.
 *
 * @property gender `null` if none was picked or none is asked.
 * @property forms One entry per field, in the order of [FormsQuestion.forms].
 */
data class TypedForms(val gender: Gender?, val forms: List<String>)

/** Checked forms with all a review of the forms card needs. "Reveal forms" is empty [typed] forms that are wrong. */
data class FormsCheck(
    val typed: TypedForms,
    val verdict: FormsVerdict,
    val override: RatingOverride?,
    val shownAt: Instant,
    val checkedAt: Instant,
) {
    private val autoRating get() = verdict.toRating()
    val rating get() = override?.rating ?: autoRating
    val availableOverride get() = autoRating.availableOverride(override)
    val duration: Duration get() = reviewDuration(shownAt, checkedAt)

    /** The typed parts in the order they were asked, an asked gender as its article. A part left blank is empty. */
    val answeredParts: List<String>
        get() {
            // An asked gender keeps its part when none was picked, so the forms stay at their place
            val gender = if (verdict.genderCorrect != null) listOf(typed.gender?.article.orEmpty()) else emptyList()
            return gender + typed.forms
        }

    /** `null` if this check doesn't take [next]. `null` as [next] undoes the override. */
    fun withOverride(next: RatingOverride?): FormsCheck? =
        takeIf { if (next == null) override != null else next == availableOverride }?.copy(override = next)
}

private val Gender.article: String
    get() = when (this) {
        Gender.Ultra -> "en"
        Gender.Neutra -> "ett"
    }

// A pause in the middle of a question, e.g. with the phone put away, would otherwise count as thinking time
private val MAX_REVIEW_DURATION = 60.seconds

internal fun reviewDuration(shownAt: Instant, checkedAt: Instant): Duration =
    minOf(checkedAt - shownAt, MAX_REVIEW_DURATION)

