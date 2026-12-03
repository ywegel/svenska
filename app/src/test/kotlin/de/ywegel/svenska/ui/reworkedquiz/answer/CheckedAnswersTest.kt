package de.ywegel.svenska.ui.reworkedquiz.answer

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.compare.EditStep
import de.ywegel.svenska.domain.quiz.compare.check
import de.ywegel.svenska.domain.quiz.step.FormsCheck
import de.ywegel.svenska.domain.quiz.step.TranslationCheck
import de.ywegel.svenska.domain.quiz.step.TranslationQuestion
import de.ywegel.svenska.domain.quiz.step.TypedForms
import one.felsen.fsrskt.fsrs6.FsrsRating
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import kotlin.time.Instant

class CheckedAnswersTest {
    @ParameterizedTest
    @MethodSource("translations")
    fun `A checked translation shows its final rating, why it differs and the letters that were off`(
        verdict: AnswerVerdict,
        override: RatingOverride?,
        expected: AnswerFieldState.Answered,
    ) {
        // Given
        val check = TranslationCheck(SV_DE, typed = "", verdict, override, shownAt = NOW, checkedAt = NOW)

        // When
        val answered = check.toAnswered()

        // Then
        expectThat(answered).isEqualTo(expected)
    }

    @ParameterizedTest
    @MethodSource("forms")
    fun `Checked forms show their final rating and whether it was overridden`(
        typed: TypedForms,
        override: RatingOverride?,
        expected: AnswerFieldState.Answered,
    ) {
        // When
        val answered = formsCheck(NOUN, typed, override).toAnswered()

        // Then
        expectThat(answered).isEqualTo(expected)
    }

    @ParameterizedTest
    @MethodSource("answerLines")
    fun `The typed forms show in one line without blank parts`(
        question: FormsQuestion,
        typed: TypedForms,
        expected: String,
    ) {
        // When
        val line = formsCheck(question, typed).answerLine

        // Then
        expectThat(line).isEqualTo(expected)
    }

    companion object {
        private val NOW = Instant.parse("2026-12-02T10:00:00Z")

        private val SV_DE = TranslationQuestion.SvDe(rightInARow = null)
        private val NOUN = FormsQuestion.Noun(Gender.Ultra, plural = "bilar")
        private val VERB = FormsQuestion.Verb(past = "köpte", supine = "köpt")

        private val RIGHT_NOUN = TypedForms(Gender.Ultra, listOf("bilar"))
        private val WRONG_NOUN = TypedForms(Gender.Neutra, listOf("bilor"))

        private val TYPO = AnswerVerdict.Typo(
            alignment = listOf(EditStep.Match("W", "W"), EditStep.SwappedLetters("na", "an"), EditStep.Match("d", "d")),
        )

        private fun formsCheck(question: FormsQuestion, typed: TypedForms, override: RatingOverride? = null) =
            FormsCheck(typed, question.check(typed.gender, typed.forms), override, shownAt = NOW, checkedAt = NOW)

        @JvmStatic
        fun translations(): List<Arguments> = listOf(
            argumentSet(
                "right",
                AnswerVerdict.Correct,
                null,
                AnswerFieldState.Answered(FsrsRating.GOOD, note = null, marks = null),
            ),
            argumentSet(
                "typo",
                TYPO,
                null,
                AnswerFieldState.Answered(FsrsRating.GOOD, RatingNote.TYPO, TYPO.alignment),
            ),
            argumentSet(
                "wrong",
                AnswerVerdict.Wrong,
                null,
                AnswerFieldState.Answered(FsrsRating.AGAIN, note = null, marks = null),
            ),
            argumentSet(
                "wrong, overridden as right",
                AnswerVerdict.Wrong,
                RatingOverride.ACTUALLY_CORRECT,
                AnswerFieldState.Answered(FsrsRating.GOOD, RatingNote.OVERRIDDEN, marks = null),
            ),
            argumentSet(
                "typo, overridden as easy",
                TYPO,
                RatingOverride.EASY,
                AnswerFieldState.Answered(FsrsRating.EASY, RatingNote.OVERRIDDEN, TYPO.alignment),
            ),
        )

        @JvmStatic
        fun forms(): List<Arguments> = listOf(
            argumentSet(
                "right",
                RIGHT_NOUN,
                null,
                AnswerFieldState.Answered(FsrsRating.GOOD, note = null, marks = null),
            ),
            argumentSet(
                "wrong",
                WRONG_NOUN,
                null,
                AnswerFieldState.Answered(FsrsRating.AGAIN, note = null, marks = null),
            ),
            argumentSet(
                "wrong, overridden as right",
                WRONG_NOUN,
                RatingOverride.ACTUALLY_CORRECT,
                AnswerFieldState.Answered(FsrsRating.GOOD, RatingNote.OVERRIDDEN, marks = null),
            ),
        )

        @JvmStatic
        fun answerLines(): List<Arguments> = listOf(
            Arguments.of(NOUN, RIGHT_NOUN, "en · bilar"),
            Arguments.of(NOUN, TypedForms(gender = null, listOf("bilar")), "bilar"),
            Arguments.of(VERB, TypedForms(gender = null, listOf("köpte", "köpt")), "köpte · köpt"),
            Arguments.of(VERB, TypedForms(gender = null, listOf("", "")), ""),
        )
    }
}
