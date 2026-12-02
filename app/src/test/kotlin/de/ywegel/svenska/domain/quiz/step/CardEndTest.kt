package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.Review
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.compare.check
import de.ywegel.svenska.domain.quiz.session.QuizItem
import one.felsen.fsrskt.fsrs6.FsrsRating
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CardEndTest {
    @ParameterizedTest
    @MethodSource("repeats")
    fun `Only the parts with a final Again are repeated`(step: QuizStep, expected: QuizItem?) {
        // When
        val repeat = step.repeat

        // Then
        expectThat(repeat).isEqualTo(expected)
    }

    @ParameterizedTest
    @MethodSource("reviewedFacets")
    fun `Leaving a card saves each facet answered so far`(step: QuizStep, expected: List<QuizFacet>) {
        // When
        val facets = step.reviews.map { it.facet }

        // Then
        expectThat(facets).isEqualTo(expected)
    }

    @Test
    fun `A review saves the final rating, the typed answer and the time of the check`() {
        // Given
        val check = translation(SV_DE, AnswerVerdict.Wrong, RatingOverride.ACTUALLY_CORRECT, typed = "Wagen")

        // When
        val review = QuizStep.TranslationAnswered(BIL, check).reviews.single()

        // Then
        expectThat(review).isEqualTo(
            Review(
                vocabulary = BIL,
                facet = QuizFacet.SV_DE,
                rating = FsrsRating.GOOD,
                rawAnswer = "Wagen",
                reviewAt = NOW,
                duration = 5.seconds,
            ),
        )
    }

    @ParameterizedTest
    @MethodSource("formsAnswers")
    fun `The raw answer of the forms joins the asked parts in their order`(
        question: FormsQuestion,
        typed: TypedForms,
        expected: String,
    ) {
        // Given
        val step = QuizStep.FormsAnswered(BIL, translation = null, check = formsCheck(typed, question))

        // When
        val rawAnswer = step.reviews.single().rawAnswer

        // Then
        expectThat(rawAnswer).isEqualTo(expected)
    }

    companion object {
        private val SHOWN_AT = Instant.parse("2026-12-02T10:00:00Z")
        private val NOW = SHOWN_AT + 5.seconds

        private val BIL = vocabulary(word = "bil", translation = "Auto")

        private val NOUN = FormsQuestion.Noun(Gender.Ultra, plural = "bilar")
        private val VERB = FormsQuestion.Verb(past = "köpte", supine = "köpt")

        private val SV_DE = TranslationQuestion.SvDe(rightInARow = null)
        private val DE_SV = TranslationQuestion.DeSv(formsQuestion = null)
        private val DE_SV_WITH_FORMS = TranslationQuestion.DeSv(formsQuestion = NOUN)

        private fun translation(
            question: TranslationQuestion,
            verdict: AnswerVerdict,
            override: RatingOverride? = null,
            typed: String = "",
        ) = TranslationCheck(question, typed, verdict, override, shownAt = SHOWN_AT, checkedAt = NOW)

        private fun formsCheck(typed: TypedForms, question: FormsQuestion = NOUN) = FormsCheck(
            typed = typed,
            verdict = question.check(typed.gender, typed.forms),
            override = null,
            shownAt = SHOWN_AT,
            checkedAt = NOW,
        )

        private val RIGHT_FORMS = formsCheck(TypedForms(Gender.Ultra, listOf("bilar")))
        private val WRONG_FORMS = formsCheck(TypedForms(Gender.Neutra, listOf("bilor")))

        private fun translated(
            question: TranslationQuestion,
            verdict: AnswerVerdict,
            override: RatingOverride? = null,
        ) = QuizStep.TranslationAnswered(BIL, translation(question, verdict, override))

        private fun withForms(verdict: AnswerVerdict, forms: FormsCheck) =
            QuizStep.FormsAnswered(BIL, translation(DE_SV_WITH_FORMS, verdict), forms)

        @JvmStatic
        fun repeats(): List<Arguments> = listOf(
            argumentSet("right translation", translated(SV_DE, AnswerVerdict.Correct), null),
            argumentSet("wrong German translation", translated(SV_DE, AnswerVerdict.Wrong), QuizItem.SvDe(BIL)),
            argumentSet("wrong Swedish word", translated(DE_SV, AnswerVerdict.Wrong), QuizItem.DeSv(BIL)),
            argumentSet(
                "Swedish typo, its Hard passes",
                translated(DE_SV, AnswerVerdict.Typo(alignment = emptyList())),
                null,
            ),
            argumentSet(
                "wrong answer overridden as right",
                translated(SV_DE, AnswerVerdict.Wrong, RatingOverride.ACTUALLY_CORRECT),
                null,
            ),
            argumentSet("Swedish word and forms right", withForms(AnswerVerdict.Correct, RIGHT_FORMS), null),
            argumentSet(
                "only the Swedish word wrong",
                withForms(AnswerVerdict.Wrong, RIGHT_FORMS),
                QuizItem.DeSv(BIL, withForms = false),
            ),
            argumentSet(
                "only the forms wrong",
                withForms(AnswerVerdict.Correct, WRONG_FORMS),
                QuizItem.Forms(BIL),
            ),
            argumentSet(
                "Swedish word and forms wrong",
                withForms(AnswerVerdict.Wrong, WRONG_FORMS),
                QuizItem.DeSv(BIL, withForms = true),
            ),
            argumentSet(
                "wrong forms without a translation",
                QuizStep.FormsAnswered(BIL, translation = null, WRONG_FORMS),
                QuizItem.Forms(BIL),
            ),
            argumentSet("intro", QuizStep.WordIntro(BIL), null),
        )

        @JvmStatic
        fun reviewedFacets(): List<Arguments> = listOf(
            argumentSet("translation result", translated(SV_DE, AnswerVerdict.Correct), listOf(QuizFacet.SV_DE)),
            argumentSet(
                "forms question after the Swedish word",
                QuizStep.FormsAsked(BIL, NOUN, translation(DE_SV_WITH_FORMS, AnswerVerdict.Correct), NOW),
                listOf(QuizFacet.DE_SV),
            ),
            argumentSet(
                "forms result after the Swedish word",
                withForms(AnswerVerdict.Correct, RIGHT_FORMS),
                listOf(QuizFacet.DE_SV, QuizFacet.FORMS),
            ),
            argumentSet(
                "forms result without a translation",
                QuizStep.FormsAnswered(BIL, translation = null, RIGHT_FORMS),
                listOf(QuizFacet.FORMS),
            ),
            argumentSet(
                "forms question without a translation",
                QuizStep.FormsAsked(BIL, NOUN, translation = null, SHOWN_AT),
                emptyList<QuizFacet>(),
            ),
            argumentSet(
                "translation question",
                QuizStep.TranslationAsked(BIL, SV_DE, SHOWN_AT),
                emptyList<QuizFacet>(),
            ),
            argumentSet("intro", QuizStep.FormsIntro(BIL), emptyList<QuizFacet>()),
        )

        @JvmStatic
        fun formsAnswers() = listOf(
            Arguments.of(NOUN, TypedForms(Gender.Ultra, listOf("bilar")), "en|bilar"),
            Arguments.of(NOUN, TypedForms(Gender.Neutra, listOf("bilor")), "ett|bilor"),
            // "Reveal forms" keeps an empty part per asked field
            Arguments.of(NOUN, TypedForms(gender = null, listOf("")), "|"),
            Arguments.of(VERB, TypedForms(gender = null, listOf("köpte", "köpt")), "köpte|köpt"),
        )
    }
}
