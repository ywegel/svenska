package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.compare.AnswerChecker
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.compare.FormVerdict
import de.ywegel.svenska.domain.quiz.compare.FormsVerdict
import de.ywegel.svenska.domain.quiz.session.QuizItem
import de.ywegel.svenska.domain.quiz.step.QuizStepStateMachineTest.Companion.NOW
import de.ywegel.svenska.domain.quiz.step.QuizStepStateMachineTest.Companion.SHOWN_AT
import one.felsen.fsrskt.fsrs6.FsrsRating
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isA
import strikt.assertions.isEqualTo
import strikt.assertions.isNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class QuizStepStateMachineTest {
    // lykta is another word for lamp, so typing it gets a second try
    private val checker =
        AnswerChecker(translationsByWord = mapOf("lampa" to listOf("lamp"), "lykta" to listOf("lamp")))

    @Nested
    inner class CheckTranslation {
        @Test
        fun `A right translation is answered`() {
            // Given
            val step = QuizStep.TranslationAsked(LAMPA, SV_DE, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.CheckTranslation(typed = "lamp", now = NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.TranslationAnswered(LAMPA, translationCheck(typed = "lamp", verdict = AnswerVerdict.Correct)),
            )
        }

        @Test
        fun `A Swedish answer is checked against the word with its prefix and suffix`() {
            // Given
            val kaennaSig = vocabulary(word = "känna", wordPrefix = "att", wordSuffix = "sig")
            val step = QuizStep.TranslationAsked(kaennaSig, DE_SV, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.CheckTranslation(typed = "att känna sig", now = NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.TranslationAnswered(
                    kaennaSig,
                    translationCheck(typed = "att känna sig", verdict = AnswerVerdict.Correct, question = DE_SV),
                ),
            )
        }

        @Test
        fun `A Swedish answer with forms asks the forms next, carrying the translation`() {
            // Given
            val question = DE_SV.copy(formsQuestion = LAMPA_FORMS)
            val step = QuizStep.TranslationAsked(LAMPA, question, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.CheckTranslation(typed = "lampa", now = NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.FormsAsked(
                    vocabulary = LAMPA,
                    question = LAMPA_FORMS,
                    translation = translationCheck("lampa", AnswerVerdict.Correct, question),
                    shownAt = NOW,
                ),
            )
        }

        @Test
        fun `Another word with the same translation gets a second try that keeps the time it was shown`() {
            // Given
            val step = QuizStep.TranslationAsked(LAMPA, DE_SV, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.CheckTranslation(typed = "lykta", now = NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.TranslationAsked(LAMPA, DE_SV.copy(rejectedSynonym = "lykta"), shownAt = SHOWN_AT),
            )
        }

        @Test
        fun `Another word with the same translation on the second try is checked`() {
            // Given
            val secondTry = DE_SV.copy(rejectedSynonym = "lykta")
            val step = QuizStep.TranslationAsked(LAMPA, secondTry, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.CheckTranslation(typed = "lykta", now = NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.TranslationAnswered(
                    LAMPA,
                    translationCheck(typed = "lykta", verdict = AnswerVerdict.Wrong, question = secondTry),
                ),
            )
        }

        @Test
        fun `A native answer gets no second try`() {
            // Given
            val step = QuizStep.TranslationAsked(LAMPA, SV_DE, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.CheckTranslation(typed = "lykta", now = NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.TranslationAnswered(LAMPA, translationCheck(typed = "lykta", verdict = AnswerVerdict.Wrong)),
            )
        }
    }

    @Nested
    inner class RevealAnswer {
        @Test
        fun `Revealing the answer checks an empty translation`() {
            // Given
            val step = QuizStep.TranslationAsked(LAMPA, SV_DE, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.RevealAnswer(NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.TranslationAnswered(LAMPA, translationCheck(typed = "", verdict = AnswerVerdict.Wrong)),
            )
        }
    }

    @Nested
    inner class CheckFormsAndRevealForms {
        @Test
        fun `Checked forms are answered, keeping the translation`() {
            // Given
            val translation = translationCheck("lampa", AnswerVerdict.Correct, DE_SV.copy(formsQuestion = LAMPA_FORMS))
            val step = QuizStep.FormsAsked(LAMPA, LAMPA_FORMS, translation, SHOWN_AT)
            val typed = TypedForms(gender = Gender.Ultra, forms = listOf("lampor"))

            // When
            val next = step.on(QuizStepEvent.CheckForms(typed, now = NOW), checker)

            // Then
            expectThat(next).isEqualTo(
                QuizStep.FormsAnswered(
                    vocabulary = LAMPA,
                    translation = translation,
                    check = FormsCheck(
                        typed = typed,
                        verdict = FormsVerdict(genderCorrect = true, forms = listOf(FormVerdict.Correct)),
                        override = null,
                        shownAt = SHOWN_AT,
                        checkedAt = NOW,
                    ),
                ),
            )
        }

        @Test
        fun `Revealing the forms checks one empty field per form`() {
            // Given
            val verbForms = FormsQuestion.Verb(past = "kände", supine = "känt")
            val step = QuizStep.FormsAsked(vocabulary(word = "känna"), verbForms, translation = null, SHOWN_AT)

            // When
            val next = step.on(QuizStepEvent.RevealForms(NOW), checker)

            // Then
            expectThat(next).isA<QuizStep.FormsAnswered>().get { check }.and {
                get { typed }.isEqualTo(TypedForms(gender = null, forms = listOf("", "")))
                get { rating }.isEqualTo(FsrsRating.AGAIN)
            }
        }
    }

    @Nested
    inner class OverrideAndUndoOverride {
        @ParameterizedTest
        @MethodSource("de.ywegel.svenska.domain.quiz.step.QuizStepStateMachineTest#overridableSteps")
        fun `An available override applies to the check the step can override`(step: QuizStep, expected: QuizStep) {
            // When
            val next = step.on(QuizStepEvent.Override(RatingOverride.ACTUALLY_CORRECT), checker)

            // Then
            expectThat(next).isEqualTo(expected)
        }

        @Test
        fun `An override the rating doesn't offer is ignored`() {
            // Given
            val step = QuizStep.TranslationAnswered(LAMPA, WRONG_TRANSLATION)

            // When
            val next = step.on(QuizStepEvent.Override(RatingOverride.EASY), checker)

            // Then
            expectThat(next).isNull()
        }

        @Test
        fun `A second override is ignored`() {
            // Given
            val overridden = WRONG_TRANSLATION.copy(override = RatingOverride.ACTUALLY_CORRECT)
            val step = QuizStep.TranslationAnswered(LAMPA, overridden)

            // When
            val next = step.on(QuizStepEvent.Override(RatingOverride.EASY), checker)

            // Then
            expectThat(next).isNull()
        }

        @Test
        fun `Undoing an override restores the automatic rating`() {
            // Given
            val overridden = WRONG_TRANSLATION.copy(override = RatingOverride.ACTUALLY_CORRECT)
            val step = QuizStep.TranslationAnswered(LAMPA, overridden)

            // When
            val next = step.on(QuizStepEvent.UndoOverride, checker)

            // Then
            expectThat(next).isEqualTo(QuizStep.TranslationAnswered(LAMPA, WRONG_TRANSLATION))
        }
    }

    @Nested
    inner class FirstStep {
        @ParameterizedTest
        @MethodSource("de.ywegel.svenska.domain.quiz.step.QuizStepStateMachineTest#firstSteps")
        fun `Each item starts with its step`(item: QuizItem, expected: QuizStep) {
            // When
            val step = item.firstStep(SHOWN_AT)

            // Then
            expectThat(step).isEqualTo(expected)
        }

        @Test
        fun `A Swedish item whose forms can't be asked any more asks only the translation`() {
            // Given
            val flagged = LAMPA.copy(formsNeedReview = true)

            // When
            val step = QuizItem.DeSv(flagged, withForms = true).firstStep(SHOWN_AT)

            // Then
            expectThat(step).isEqualTo(QuizStep.TranslationAsked(flagged, DE_SV, SHOWN_AT))
        }
    }

    @ParameterizedTest
    @MethodSource("ignoredEvents")
    fun `A step ignores events it doesn't take`(step: QuizStep, event: QuizStepEvent) {
        // When
        val next = step.on(event, checker)

        // Then
        expectThat(next).isNull()
    }

    companion object {
        private val SHOWN_AT = Instant.parse("2026-12-02T10:00:00Z")
        private val NOW = SHOWN_AT + 5.seconds

        private val LAMPA = vocabulary(word = "lampa", translation = "lamp").copy(form2 = "lampor")
        private val LAMPA_FORMS = FormsQuestion.Noun(Gender.Ultra, plural = "lampor")

        private val SV_DE = TranslationQuestion.SvDe(rightInARow = null)
        private val DE_SV = TranslationQuestion.DeSv(formsQuestion = null)

        /** A translation shown at [SHOWN_AT] and checked at [NOW], without an override. */
        private fun translationCheck(
            typed: String,
            verdict: AnswerVerdict,
            question: TranslationQuestion = SV_DE,
        ) = TranslationCheck(
            question = question,
            typed = typed,
            verdict = verdict,
            override = null,
            shownAt = SHOWN_AT,
            checkedAt = NOW,
        )

        private val WRONG_TRANSLATION = translationCheck(typed = "ljus", verdict = AnswerVerdict.Wrong)

        private val WRONG_FORMS = FormsCheck(
            typed = TypedForms(gender = Gender.Neutra, forms = listOf("lampor")),
            verdict = FormsVerdict(genderCorrect = false, forms = listOf(FormVerdict.Correct)),
            override = null,
            shownAt = SHOWN_AT,
            checkedAt = NOW,
        )

        @JvmStatic
        fun ignoredEvents(): List<Arguments> {
            val translationAsked = QuizStep.TranslationAsked(LAMPA, SV_DE, SHOWN_AT)
            val formsOnlyAsked = QuizStep.FormsAsked(LAMPA, LAMPA_FORMS, translation = null, SHOWN_AT)
            val typedForms = TypedForms(gender = Gender.Ultra, forms = listOf("lampor"))
            return listOf(
                argumentSet(
                    "translation checked twice",
                    QuizStep.TranslationAnswered(LAMPA, WRONG_TRANSLATION),
                    QuizStepEvent.CheckTranslation(typed = "lamp", now = NOW),
                ),
                argumentSet(
                    "answer revealed twice",
                    QuizStep.TranslationAnswered(LAMPA, WRONG_TRANSLATION),
                    QuizStepEvent.RevealAnswer(NOW),
                ),
                argumentSet(
                    "forms checked while the translation is asked",
                    translationAsked,
                    QuizStepEvent.CheckForms(typedForms, now = NOW),
                ),
                argumentSet(
                    "forms revealed twice",
                    QuizStep.FormsAnswered(LAMPA, translation = null, WRONG_FORMS),
                    QuizStepEvent.RevealForms(NOW),
                ),
                argumentSet(
                    "override of an intro",
                    QuizStep.WordIntro(LAMPA),
                    QuizStepEvent.Override(RatingOverride.ACTUALLY_CORRECT),
                ),
                argumentSet(
                    "override before the translation is checked",
                    translationAsked,
                    QuizStepEvent.Override(RatingOverride.ACTUALLY_CORRECT),
                ),
                argumentSet(
                    "override while only the forms are asked",
                    formsOnlyAsked,
                    QuizStepEvent.Override(RatingOverride.ACTUALLY_CORRECT),
                ),
                argumentSet(
                    "undo without an override",
                    QuizStep.TranslationAnswered(LAMPA, WRONG_TRANSLATION),
                    QuizStepEvent.UndoOverride,
                ),
            )
        }

        @JvmStatic
        fun firstSteps(): List<Arguments> = listOf(
            argumentSet(
                "word intro",
                QuizItem.WordIntro(QuizItem.SvDe(LAMPA)),
                QuizStep.WordIntro(LAMPA),
            ),
            argumentSet(
                "forms intro",
                QuizItem.FormsIntro(QuizItem.Forms(LAMPA)),
                QuizStep.FormsIntro(LAMPA),
            ),
            argumentSet(
                "German translation",
                QuizItem.SvDe(LAMPA),
                QuizStep.TranslationAsked(LAMPA, SV_DE, SHOWN_AT),
            ),
            argumentSet(
                "Swedish word",
                QuizItem.DeSv(LAMPA),
                QuizStep.TranslationAsked(LAMPA, DE_SV, SHOWN_AT),
            ),
            argumentSet(
                "Swedish word with forms",
                QuizItem.DeSv(LAMPA, withForms = true),
                QuizStep.TranslationAsked(LAMPA, DE_SV.copy(formsQuestion = LAMPA_FORMS), SHOWN_AT),
            ),
            argumentSet(
                "forms only",
                QuizItem.Forms(LAMPA),
                QuizStep.FormsAsked(LAMPA, LAMPA_FORMS, translation = null, SHOWN_AT),
            ),
        )

        @JvmStatic
        fun overridableSteps(): List<Arguments> {
            val translation = translationCheck("ljus", AnswerVerdict.Wrong, DE_SV.copy(formsQuestion = LAMPA_FORMS))
            val overriddenTranslation = translation.copy(override = RatingOverride.ACTUALLY_CORRECT)
            return listOf(
                argumentSet(
                    "translation result overrides its translation",
                    QuizStep.TranslationAnswered(LAMPA, WRONG_TRANSLATION),
                    QuizStep.TranslationAnswered(
                        LAMPA,
                        WRONG_TRANSLATION.copy(override = RatingOverride.ACTUALLY_CORRECT),
                    ),
                ),
                argumentSet(
                    "forms question overrides the translation above them",
                    QuizStep.FormsAsked(LAMPA, LAMPA_FORMS, translation, SHOWN_AT),
                    QuizStep.FormsAsked(LAMPA, LAMPA_FORMS, overriddenTranslation, SHOWN_AT),
                ),
                argumentSet(
                    "forms result overrides only the forms",
                    QuizStep.FormsAnswered(LAMPA, translation, WRONG_FORMS),
                    QuizStep.FormsAnswered(
                        LAMPA,
                        translation,
                        WRONG_FORMS.copy(override = RatingOverride.ACTUALLY_CORRECT),
                    ),
                ),
            )
        }
    }
}
