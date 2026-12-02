package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.domain.quiz.session.QuizItem
import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.firstStep
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import strikt.assertions.isNull
import kotlin.time.Instant

class QuizRunStateMachineTest {
    @Test
    fun `A loaded session starts with its first item`() {
        // Given
        val session = QuizSession(items(1..2))

        // When
        val state = QuizRunState.Loading.on(QuizRunEvent.Loaded(session, NOW))

        // Then
        expectThat(state).isEqualTo(running(session))
    }

    @Test
    fun `A loaded session without items is done right away`() {
        // When
        val state = QuizRunState.Loading.on(QuizRunEvent.Loaded(QuizSession(emptyList()), NOW))

        // Then
        expectThat(state).isEqualTo(QuizRunState.Summary(SessionStats()))
    }

    @Test
    fun `A done card moves on to the next item, its repeat queued`() {
        // Given
        val session = QuizSession(items(1..2))

        // When
        val state = running(session).on(QuizRunEvent.CardDone(repeat = item(1), NOW))

        // Then
        expectThat(state).isEqualTo(running(session.answer(repeat = item(1))))
    }

    @Test
    fun `The last done card ends the session with its stats`() {
        // When
        val state = running(QuizSession(items(1..1)), STATS).on(QuizRunEvent.CardDone(repeat = null, NOW))

        // Then
        expectThat(state).isEqualTo(QuizRunState.Summary(STATS))
    }

    @Test
    fun `A done card at the end of a round takes a break`() {
        // Given
        val session = QuizSession(items(1..30)).answer(times = 24)

        // When
        val state = running(session, STATS).on(QuizRunEvent.CardDone(repeat = null, NOW))

        // Then
        expectThat(state).isEqualTo(QuizRunState.Break(session.answer(), STATS))
    }

    @Test
    fun `Continuing after a break asks the next item`() {
        // Given
        val session = QuizSession(items(1..30)).answer(times = 25)

        // When
        val state = QuizRunState.Break(session, STATS).on(QuizRunEvent.Continue(NOW))

        // Then
        expectThat(state).isEqualTo(running(session.continueRound(), STATS))
    }

    @Test
    fun `Finishing at a break ends the session with its stats`() {
        // Given
        val session = QuizSession(items(1..30)).answer(times = 25)

        // When
        val state = QuizRunState.Break(session, STATS).on(QuizRunEvent.Finish)

        // Then
        expectThat(state).isEqualTo(QuizRunState.Summary(STATS))
    }

    @ParameterizedTest
    @MethodSource("ignoredEvents")
    fun `A state ignores events it doesn't take`(state: QuizRunState, event: QuizRunEvent) {
        // When
        val next = state.on(event)

        // Then
        expectThat(next).isNull()
    }

    // The step comes from firstStep, so these tests only check which item is asked, not how its card starts
    private fun running(session: QuizSession, stats: SessionStats = SessionStats()) =
        QuizRunState.Running(session, checkNotNull(session.current).firstStep(NOW), stats)

    private fun QuizSession.answer(times: Int): QuizSession = (1..times).fold(this) { session, _ -> session.answer() }

    companion object {
        private val NOW = Instant.parse("2026-12-02T10:00:00Z")
        private val STATS = SessionStats(rightCount = 3, toRepeatCount = 1)

        // Built once, as vocabulary() stamps the current time
        private val ITEMS = (1..30).map { QuizItem.SvDe(vocabulary(id = it)) }

        private fun item(id: Int) = ITEMS[id - 1]

        private fun items(ids: IntRange) = ids.map(::item)

        @JvmStatic
        fun ignoredEvents() = listOf(
            Arguments.of(QuizRunState.Loading, QuizRunEvent.CardDone(repeat = null, NOW)),
            Arguments.of(
                QuizRunState.Break(QuizSession(items(1..1)), STATS),
                QuizRunEvent.CardDone(repeat = null, NOW),
            ),
            Arguments.of(QuizRunState.Summary(STATS), QuizRunEvent.Continue(NOW)),
            Arguments.of(QuizRunState.Summary(STATS), QuizRunEvent.Finish),
            Arguments.of(QuizRunState.Summary(STATS), QuizRunEvent.Loaded(QuizSession(items(1..1)), NOW)),
        )
    }
}
