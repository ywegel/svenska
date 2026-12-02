package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.compare.check
import de.ywegel.svenska.testdata.ReferenceWords
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import kotlin.time.Instant

class CardEndTest {
    @ParameterizedTest
    @MethodSource("formsAnswers")
    fun `The raw answer of the forms joins the asked parts in their order`(
        question: FormsQuestion,
        typed: TypedForms,
        expected: String,
    ) {
        // Given
        val check = FormsCheck(
            typed = typed,
            verdict = question.check(typed.gender, typed.forms),
            override = null,
            shownAt = NOW,
            checkedAt = NOW,
        )
        val step = QuizStep.FormsAnswered(BIL, translation = null, check = check)

        // When
        val rawAnswer = step.reviews.single().rawAnswer

        // Then
        expectThat(rawAnswer).isEqualTo(expected)
    }

    companion object {
        private val NOW = Instant.parse("2026-12-02T10:00:00Z")
        private val BIL = ReferenceWords.byWord("bil").toVocabulary()

        private val NOUN = FormsQuestion.Noun(Gender.Ultra, plural = "bilar")
        private val VERB = FormsQuestion.Verb(past = "köpte", supine = "köpt")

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
