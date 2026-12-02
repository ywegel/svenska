package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.compare.check
import de.ywegel.svenska.domain.quiz.step.FormsCheck
import de.ywegel.svenska.domain.quiz.step.QuizStep
import de.ywegel.svenska.domain.quiz.step.TranslationCheck
import de.ywegel.svenska.domain.quiz.step.TranslationQuestion
import de.ywegel.svenska.domain.quiz.step.TypedForms
import org.junit.jupiter.api.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import kotlin.time.Instant

class SessionStatsTest {
    @Test
    fun `A right card counts as right`() {
        // When
        val stats = counted(svDe(AnswerVerdict.Correct))

        // Then
        expectThat(stats.rightAndToRepeat).isEqualTo(1 to 0)
    }

    @Test
    fun `A wrong card counts as to repeat`() {
        // When
        val stats = counted(svDe(AnswerVerdict.Wrong))

        // Then
        expectThat(stats.rightAndToRepeat).isEqualTo(0 to 1)
    }

    @Test
    fun `A card counts by its final rating`() {
        // When
        val stats = counted(svDe(AnswerVerdict.Wrong, RatingOverride.ACTUALLY_CORRECT))

        // Then
        expectThat(stats.rightAndToRepeat).isEqualTo(1 to 0)
    }

    @Test
    fun `A Swedish word with its forms is one card, to repeat if a part is wrong`() {
        // When
        val stats = counted(deSvWithForms(AnswerVerdict.Correct, formsRight = false))

        // Then
        expectThat(stats.rightAndToRepeat).isEqualTo(0 to 1)
    }

    @Test
    fun `A repeat doesn't count`() {
        // When
        val stats = counted(svDe(AnswerVerdict.Wrong), svDe(AnswerVerdict.Correct))

        // Then
        expectThat(stats.rightAndToRepeat).isEqualTo(0 to 1)
    }

    @Test
    fun `A repeat of only the forms doesn't count`() {
        // When
        val stats = counted(deSvWithForms(AnswerVerdict.Correct, formsRight = false), formsOnly(formsRight = true))

        // Then
        expectThat(stats.rightAndToRepeat).isEqualTo(0 to 1)
    }

    @Test
    fun `A second card of the same word counts`() {
        // Given: the word's SV_DE card is due and its forms are new
        val steps = arrayOf(svDe(AnswerVerdict.Correct), QuizStep.FormsIntro(BIL), formsOnly(formsRight = false))

        // When
        val stats = counted(*steps)

        // Then
        expectThat(stats.rightAndToRepeat).isEqualTo(1 to 1)
    }

    @Test
    fun `Intros only count as new`() {
        // When
        val stats = counted(QuizStep.WordIntro(BIL), QuizStep.FormsIntro(BIL), QuizStep.FormsIntro(BIL))

        // Then
        expectThat(stats).isEqualTo(SessionStats(newWordsCount = 1, newFormsCount = 2))
    }

    private fun counted(vararg steps: QuizStep): SessionStats = steps.fold(SessionStats(), SessionStats::counted)

    private val SessionStats.rightAndToRepeat get() = rightCount to toRepeatCount

    private fun svDe(verdict: AnswerVerdict, override: RatingOverride? = null) =
        QuizStep.TranslationAnswered(BIL, translation(TranslationQuestion.SvDe(rightInARow = null), verdict, override))

    private fun deSvWithForms(verdict: AnswerVerdict, formsRight: Boolean) = QuizStep.FormsAnswered(
        vocabulary = BIL,
        translation = translation(TranslationQuestion.DeSv(formsQuestion = NOUN), verdict),
        check = forms(formsRight),
    )

    private fun formsOnly(formsRight: Boolean) =
        QuizStep.FormsAnswered(BIL, translation = null, check = forms(formsRight))

    private fun translation(question: TranslationQuestion, verdict: AnswerVerdict, override: RatingOverride? = null) =
        TranslationCheck(question, typed = "", verdict, override, shownAt = NOW, checkedAt = NOW)

    private fun forms(right: Boolean): FormsCheck {
        val typed = if (right) TypedForms(Gender.Ultra, listOf("bilar")) else TypedForms(Gender.Neutra, listOf("bilor"))
        return FormsCheck(typed, NOUN.check(typed.gender, typed.forms), override = null, shownAt = NOW, checkedAt = NOW)
    }

    companion object {
        private val NOW = Instant.parse("2026-12-02T10:00:00Z")
        private val BIL = vocabulary(word = "bil", translation = "Auto")
        private val NOUN = FormsQuestion.Noun(Gender.Ultra, plural = "bilar")
    }
}
