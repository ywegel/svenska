package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.compare.FormVerdict
import de.ywegel.svenska.domain.quiz.compare.FormsVerdict
import de.ywegel.svenska.domain.quiz.session.QuizItem
import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.FormsCheck
import de.ywegel.svenska.domain.quiz.step.QuizStep
import de.ywegel.svenska.domain.quiz.step.TranslationCheck
import de.ywegel.svenska.domain.quiz.step.TranslationQuestion
import de.ywegel.svenska.domain.quiz.step.TypedForms
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import kotlin.time.Instant

class QuizRunStateTest {
    @ParameterizedTest
    @MethodSource("stepsOfTheFirstOfTwoCards")
    fun `Leaving keeps the shown card due until its result is shown`(step: QuizStep, expected: Int) {
        // Given
        val running = QuizRunState.Running(SESSION, step, SessionStats())

        // When
        val stillDue = running.stillDueWhenLeft

        // Then
        expectThat(stillDue).isEqualTo(expected)
    }

    companion object {
        private val NOW = Instant.parse("2026-12-03T10:00:00Z")

        private val LAMPA = vocabulary(id = 1, word = "lampa", translation = "Lampe")
        private val LAMPA_FORMS = FormsQuestion.Noun(Gender.Ultra, plural = "lampor")

        private val SESSION = QuizSession(listOf(QuizItem.DeSv(LAMPA, withForms = true), QuizItem.SvDe(LAMPA)))

        private val TRANSLATION = TranslationCheck(
            question = TranslationQuestion.DeSv(formsQuestion = LAMPA_FORMS),
            typed = "lampa",
            verdict = AnswerVerdict.Correct,
            override = null,
            shownAt = NOW,
            checkedAt = NOW,
        )

        private val FORMS = FormsCheck(
            typed = TypedForms(Gender.Ultra, listOf("lampor")),
            verdict = FormsVerdict(genderCorrect = true, forms = listOf(FormVerdict.Correct)),
            override = null,
            shownAt = NOW,
            checkedAt = NOW,
        )

        @JvmStatic
        fun stepsOfTheFirstOfTwoCards(): List<Arguments> = listOf(
            argumentSet("intro", QuizStep.WordIntro(LAMPA), 2),
            argumentSet("translation question", QuizStep.TranslationAsked(LAMPA, TRANSLATION.question, NOW), 2),
            argumentSet("translation result", QuizStep.TranslationAnswered(LAMPA, TRANSLATION), 1),
            argumentSet(
                "forms question after the translation",
                QuizStep.FormsAsked(LAMPA, LAMPA_FORMS, TRANSLATION, NOW),
                2,
            ),
            argumentSet("forms result", QuizStep.FormsAnswered(LAMPA, TRANSLATION, FORMS), 1),
        )
    }
}
