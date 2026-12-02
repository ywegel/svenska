package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.domain.quiz.compare.AnswerChecker
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.session.QuizItem
import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.QuizStep
import de.ywegel.svenska.domain.quiz.step.QuizStepEvent
import de.ywegel.svenska.domain.quiz.step.TranslationCheck
import de.ywegel.svenska.domain.quiz.step.TranslationQuestion
import de.ywegel.svenska.domain.quiz.step.firstStep
import de.ywegel.svenska.domain.quiz.step.on
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import strikt.assertions.isNull
import kotlin.time.Instant

class QuizRunStateMachineTest {
    private val checker = AnswerChecker(translationsByWord = emptyMap())

    @Test
    fun `A loaded session starts with its first item`() {
        // Given
        val session = QuizSession(items(1..2))

        // When
        val state = QuizRunState.Loading.on(QuizRunEvent.Loaded(session, NOW), checker)

        // Then
        expectThat(state).isEqualTo(running(session))
    }

    @Test
    fun `A loaded session without items is done right away`() {
        // When
        val state = QuizRunState.Loading.on(QuizRunEvent.Loaded(QuizSession(emptyList()), NOW), checker)

        // Then
        expectThat(state).isEqualTo(QuizRunState.Summary(SessionStats()))
    }

    @Test
    fun `A step event moves the current card on, the session stays`() {
        // Given
        val session = QuizSession(items(1..2))
        val running = running(session)

        // When
        val state = running.on(QuizRunEvent.Step(QuizStepEvent.RevealAnswer(NOW)), checker)

        // Then: how the step changes is tested in QuizStepStateMachineTest
        val step = checkNotNull(running.step.on(QuizStepEvent.RevealAnswer(NOW), checker))
        expectThat(state).isEqualTo(running.copy(step = step))
    }

    @Test
    fun `A wrong card moves on to the next item, its repeat queued`() {
        // Given
        val session = QuizSession(items(1..2))

        val running = wrong(session)

        // When
        val state = running.on(QuizRunEvent.CardDone(NOW), checker)

        // Then: how the card counts is tested in SessionStatsTest
        expectThat(state).isEqualTo(running(session.answer(repeat = item(1)), SessionStats().counted(running.step)))
    }

    @Test
    fun `The last done card ends the session with its stats`() {
        // Given
        val running = done(QuizSession(items(1..1)), STATS)

        // When
        val state = running.on(QuizRunEvent.CardDone(NOW), checker)

        // Then
        expectThat(state).isEqualTo(QuizRunState.Summary(STATS.counted(running.step)))
    }

    @Test
    fun `A done card at the end of a round takes a break`() {
        // Given
        val session = QuizSession(items(1..30)).answer(times = 24)
        val running = done(session, STATS)

        // When
        val state = running.on(QuizRunEvent.CardDone(NOW), checker)

        // Then
        expectThat(state).isEqualTo(QuizRunState.Break(session.answer(), STATS.counted(running.step)))
    }

    @Test
    fun `Continuing after a break asks the next item`() {
        // Given
        val session = QuizSession(items(1..30)).answer(times = 25)

        // When
        val state = QuizRunState.Break(session, STATS).on(QuizRunEvent.Continue(NOW), checker)

        // Then
        expectThat(state).isEqualTo(running(session.continueRound(), STATS))
    }

    @Test
    fun `Finishing at a break ends the session with its stats`() {
        // Given
        val session = QuizSession(items(1..30)).answer(times = 25)

        // When
        val state = QuizRunState.Break(session, STATS).on(QuizRunEvent.Finish, checker)

        // Then
        expectThat(state).isEqualTo(QuizRunState.Summary(STATS))
    }

    @ParameterizedTest
    @MethodSource("ignoredEvents")
    fun `A state ignores events it doesn't take`(state: QuizRunState, event: QuizRunEvent) {
        // When
        val next = state.on(event, checker)

        // Then
        expectThat(next).isNull()
    }

    // The step comes from firstStep, so these tests only check which item is asked, not how its card starts
    private fun running(session: QuizSession, stats: SessionStats = SessionStats()) =
        QuizRunState.Running(session, checkNotNull(session.current).firstStep(NOW), stats)

    // A finished step that repeats nothing
    private fun done(session: QuizSession, stats: SessionStats = SessionStats()) =
        QuizRunState.Running(session, QuizStep.WordIntro(checkNotNull(session.current).vocabulary), stats)

    private fun wrong(session: QuizSession): QuizRunState.Running {
        val check = TranslationCheck(
            question = TranslationQuestion.SvDe(rightInARow = null),
            typed = "",
            verdict = AnswerVerdict.Wrong,
            override = null,
            shownAt = NOW,
            checkedAt = NOW,
        )
        val step = QuizStep.TranslationAnswered(checkNotNull(session.current).vocabulary, check)
        return QuizRunState.Running(session, step, SessionStats())
    }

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
            Arguments.of(QuizRunState.Loading, QuizRunEvent.CardDone(NOW)),
            Arguments.of(
                QuizRunState.Running(QuizSession(items(1..1)), item(1).firstStep(NOW), STATS),
                QuizRunEvent.CardDone(NOW),
            ),
            Arguments.of(
                QuizRunState.Break(QuizSession(items(1..1)), STATS),
                QuizRunEvent.CardDone(NOW),
            ),
            // The step itself doesn't take it
            Arguments.of(
                QuizRunState.Running(QuizSession(items(1..1)), item(1).firstStep(NOW), STATS),
                QuizRunEvent.Step(QuizStepEvent.UndoOverride),
            ),
            Arguments.of(
                QuizRunState.Break(QuizSession(items(1..1)), STATS),
                QuizRunEvent.Step(QuizStepEvent.RevealAnswer(NOW)),
            ),
            Arguments.of(QuizRunState.Summary(STATS), QuizRunEvent.Continue(NOW)),
            Arguments.of(QuizRunState.Summary(STATS), QuizRunEvent.Finish),
            Arguments.of(QuizRunState.Summary(STATS), QuizRunEvent.Loaded(QuizSession(items(1..1)), NOW)),
        )
    }
}
