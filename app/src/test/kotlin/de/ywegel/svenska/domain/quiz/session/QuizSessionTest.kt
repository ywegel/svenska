package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.model.vocabulary
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.api.expectThrows
import strikt.assertions.containsExactly
import strikt.assertions.isEqualTo
import strikt.assertions.isFalse
import strikt.assertions.isTrue

class QuizSessionTest {
    @Test
    fun `A repeated item comes again after four other items`() {
        // Given
        val session = QuizSession(items(1..6))

        // When
        val answered = session.answer(repeat = FORMS_OF_1)

        // Then
        expectThat(answered.remaining()).containsExactly(item(2), item(3), item(4), item(5), FORMS_OF_1, item(6))
    }

    @Test
    fun `A repeated item near the end comes last`() {
        // Given
        val session = QuizSession(items(1..2))

        // When
        val answered = session.answer(repeat = FORMS_OF_1)

        // Then
        expectThat(answered.remaining()).containsExactly(item(2), FORMS_OF_1)
    }

    @ParameterizedTest
    @MethodSource("rounds")
    fun `The session asks to continue after every 25 items, unless it is done`(
        itemCount: Int,
        answered: Int,
        expected: Boolean,
    ) {
        // Given
        val session = QuizSession(items(1..itemCount))

        // When
        val answeredSession = session.answer(times = answered)

        // Then
        expectThat(answeredSession.isEndOfRound).isEqualTo(expected)
    }

    @Test
    fun `After continuing, the next round ends after another 25 items`() {
        // Given
        val session = QuizSession(items(1..60)).answer(times = 25)

        // When
        val continued = session.continueRound()

        // Then
        expectThat(continued.isEndOfRound).isFalse()
        expectThat(continued.answer(times = 25).isEndOfRound).isTrue()
    }

    @Test
    fun `Answering a done session does nothing`() {
        // Given
        val session = QuizSession(items(1..1)).answer()

        // When
        val answered = session.answer()

        // Then
        expectThat(answered).isEqualTo(session)
    }

    @Test
    fun `The card of an intro comes after four other items`() {
        // Given
        val session = QuizSession(listOf(QuizItem.WordIntro(item(1))) + items(2..6))

        // When
        val answered = session.answer()

        // Then
        expectThat(answered.remaining()).containsExactly(item(2), item(3), item(4), item(5), item(1), item(6))
    }

    @Test
    fun `The card of an intro near the end comes last`() {
        // Given
        val session = QuizSession(listOf(QuizItem.WordIntro(item(1)), item(2)))

        // When
        val answered = session.answer()

        // Then
        expectThat(answered.remaining()).containsExactly(item(2), item(1))
    }

    @Test
    fun `An intro has nothing to repeat`() {
        // Given
        val session = QuizSession(listOf(QuizItem.WordIntro(item(1))))

        // When / Then
        expectThrows<IllegalArgumentException> { session.answer(repeat = FORMS_OF_1) }
    }

    @Test
    fun `Only an item of the answered word can be repeated`() {
        // Given
        val session = QuizSession(items(2..3))

        // When / Then
        expectThrows<IllegalArgumentException> { session.answer(repeat = FORMS_OF_1) }
    }

    @Test
    fun `Skipping a word drops all of its open items, the current one included`() {
        // Given
        val session = QuizSession(listOf(item(1), item(2), FORMS_OF_1, item(3)))

        // When
        val skipped = session.skipWord(vocabularyId = 1)

        // Then
        expectThat(skipped.remaining()).containsExactly(item(2), item(3))
    }

    @Test
    fun `Skipping a word does not count toward the round`() {
        // Given
        val session = QuizSession(items(1..30)).answer(times = 24)

        // When
        val skipped = session.skipWord(vocabularyId = 25)

        // Then
        expectThat(skipped.isEndOfRound).isFalse()
        expectThat(skipped.current).isEqualTo(item(26))
    }

    @Test
    fun `The remaining count includes the current item and repeats`() {
        // Given
        val session = QuizSession(items(1..3))

        // When
        val answered = session.answer(repeat = FORMS_OF_1)

        // Then
        expectThat(answered.remainingCount).isEqualTo(3)
    }

    private fun QuizSession.remaining(): List<QuizItem> = buildList {
        var session = this@remaining
        while (true) {
            add(session.current ?: break)
            session = session.answer()
        }
    }

    private fun QuizSession.answer(times: Int): QuizSession = (1..times).fold(this) { session, _ -> session.answer() }

    companion object {
        private val FORMS_OF_1 = QuizItem.Forms(vocabulary(id = 1))

        // Built once, as vocabulary() stamps the current time
        private val ITEMS = (1..60).map { QuizItem.SvDe(vocabulary(id = it)) }

        private fun item(id: Int) = ITEMS[id - 1]

        private fun items(ids: IntRange) = ids.map(::item)

        @JvmStatic
        fun rounds() = listOf(
            Arguments.of(30, 24, false),
            Arguments.of(30, 25, true),
            Arguments.of(25, 25, false),
        )
    }
}
