package de.ywegel.svenska.ui.reworkedquiz.run

import androidx.lifecycle.viewmodel.testing.viewModelScenario
import de.ywegel.svenska.RobolectricTest
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.QuizCard
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.domain.quiz.DAY_CUTOFF_HOUR
import de.ywegel.svenska.domain.quiz.SubmitReviewUseCase
import de.ywegel.svenska.domain.quiz.compare.CreateAnswerCheckerUseCase
import de.ywegel.svenska.domain.quiz.run.QuizRunState
import de.ywegel.svenska.domain.quiz.session.StartQuizSessionUseCase
import de.ywegel.svenska.domain.quiz.step.QuizStep
import de.ywegel.svenska.domain.quiz.step.TranslationQuestion
import de.ywegel.svenska.fakes.QuizCardRepositoryFake
import de.ywegel.svenska.fakes.QuizPoolRepositoryFake
import de.ywegel.svenska.fakes.VocabularyRepositoryFake
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import one.felsen.fsrskt.fsrs6.FsrsCard
import one.felsen.fsrskt.fsrs6.FsrsDayCounter
import one.felsen.fsrskt.fsrs6.FsrsRating
import one.felsen.fsrskt.fsrs6.FsrsScheduler
import org.junit.After
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.containsExactly
import strikt.assertions.hasSize
import strikt.assertions.isA
import strikt.assertions.isEmpty
import strikt.assertions.isEqualTo
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QuizRunViewModelTest : RobolectricTest() {
    private val dispatcher = StandardTestDispatcher()
    private val clock = TestClock(START)

    // Not the test's backgroundScope, which only runs while the test itself has work left
    private val applicationScope = CoroutineScope(dispatcher)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `The run starts with the first planned card`() = runTest(dispatcher) {
        // Given
        val cards = QuizCardRepositoryFake(dueCard(LAMPA, QuizFacet.SV_DE))

        // When
        val viewModel = quizRun(cards)
        advanceUntilIdle()

        // Then
        expectThat(viewModel.state.value).isA<QuizRunState.Running>().get { step }.isEqualTo(
            QuizStep.TranslationAsked(LAMPA, TranslationQuestion.SvDe(rightInARow = null), START_IN_MILLIS),
        )
    }

    @Test
    fun `Next saves the review of the answered card`() = runTest(dispatcher) {
        // Given
        val cards = QuizCardRepositoryFake(dueCard(LAMPA, QuizFacet.SV_DE))
        val viewModel = quizRun(cards)
        advanceUntilIdle()
        viewModel.onCheckTranslation("lamp")

        // When
        viewModel.onNext()
        advanceUntilIdle()

        // Then
        val saved = cards.savedReviews.single()
        expectThat(saved.card.facet).isEqualTo(QuizFacet.SV_DE)
        expectThat(saved.rawAnswer).isEqualTo("lamp")
        expectThat(saved.log.rating).isEqualTo(FsrsRating.GOOD)
    }

    @Test
    fun `A review is saved at the time of its check, in whole milliseconds`() = runTest(dispatcher) {
        // Given
        val cards = QuizCardRepositoryFake(dueCard(LAMPA, QuizFacet.SV_DE))
        val viewModel = quizRun(cards)
        advanceUntilIdle()
        clock.time = START + 5.seconds

        // When
        viewModel.onCheckTranslation("lamp")
        viewModel.onNext()
        advanceUntilIdle()

        // Then
        val log = cards.savedReviews.single().log
        expectThat(log.reviewAt).isEqualTo(START_IN_MILLIS + 5.seconds)
        expectThat(log.reviewDuration).isEqualTo(5.seconds)
    }

    @Test
    fun `Next while the forms are still asked saves nothing`() = runTest(dispatcher) {
        // Given
        val cards = QuizCardRepositoryFake(dueCard(LAMPA, QuizFacet.DE_SV), dueCard(LAMPA, QuizFacet.FORMS))
        val viewModel = quizRun(cards)
        advanceUntilIdle()
        viewModel.onCheckTranslation("lampa")

        // When
        viewModel.onNext()
        advanceUntilIdle()

        // Then
        expectThat(cards.savedReviews).isEmpty()
    }

    @Test
    fun `Leaving in the forms question saves only the translation above them`() = runTest(dispatcher) {
        // Given
        val cards = QuizCardRepositoryFake(dueCard(LAMPA, QuizFacet.DE_SV), dueCard(LAMPA, QuizFacet.FORMS))

        // When
        viewModelScenario { quizRun(cards) }.use { scenario ->
            val viewModel = scenario.viewModel
            advanceUntilIdle()
            viewModel.onCheckTranslation("lampa")
        }
        advanceUntilIdle()

        // Then
        expectThat(cards.savedReviews.map { it.card.facet }).containsExactly(QuizFacet.DE_SV)
    }

    @Test
    fun `Leaving after Next doesn't save the card again`() = runTest(dispatcher) {
        // Given
        val cards = QuizCardRepositoryFake(dueCard(LAMPA, QuizFacet.SV_DE), dueCard(BIL, QuizFacet.SV_DE))

        // When
        viewModelScenario { quizRun(cards) }.use { scenario ->
            val viewModel = scenario.viewModel
            advanceUntilIdle()
            viewModel.onCheckTranslation("lamp")
            viewModel.onNext()
        }
        advanceUntilIdle()

        // Then
        expectThat(cards.savedReviews).hasSize(1)
    }

    private fun quizRun(cards: QuizCardRepositoryFake) = QuizRunViewModel(
        startQuizSession = StartQuizSessionUseCase(cards, QuizPoolRepositoryFake(), TIME_ZONE),
        createAnswerChecker = CreateAnswerCheckerUseCase(VocabularyRepositoryFake(listOf(LAMPA, BIL))),
        submitReview = SubmitReviewUseCase(cards, SCHEDULER, TIME_ZONE),
        clock = clock,
        ioDispatcher = dispatcher,
        applicationScope = applicationScope,
    )

    private class TestClock(var time: Instant) : Clock {
        override fun now(): Instant = time
    }

    private companion object {
        val TIME_ZONE = TimeZone.of("Europe/Stockholm")
        val SCHEDULER = FsrsScheduler(
            enableFuzzing = false,
            dayCounter = FsrsDayCounter.calendarDays(DAY_CUTOFF_HOUR, TIME_ZONE),
        )

        // Below a millisecond, to show that the run cuts it off
        val START: Instant = Instant.parse("2026-12-02T10:00:00.000400Z")
        val START_IN_MILLIS: Instant = Instant.parse("2026-12-02T10:00:00Z")

        val LAMPA = vocabulary(id = 1, word = "lampa", translation = "lamp").copy(form2 = "lampor")
        val BIL = vocabulary(id = 2, word = "bil", translation = "Auto")

        fun dueCard(vocabulary: Vocabulary, facet: QuizFacet) =
            QuizCard(vocabulary, facet, FsrsCard(due = START - 1.days, lastReview = START - 2.days))
    }
}
