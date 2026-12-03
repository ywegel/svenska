package de.ywegel.svenska.ui.reworkedquiz.run

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.ywegel.svenska.di.ApplicationScope
import de.ywegel.svenska.di.IoDispatcher
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.Review
import de.ywegel.svenska.domain.quiz.SubmitReviewUseCase
import de.ywegel.svenska.domain.quiz.compare.AnswerChecker
import de.ywegel.svenska.domain.quiz.compare.CreateAnswerCheckerUseCase
import de.ywegel.svenska.domain.quiz.run.QuizRunEvent
import de.ywegel.svenska.domain.quiz.run.QuizRunState
import de.ywegel.svenska.domain.quiz.run.on
import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.session.StartQuizSessionUseCase
import de.ywegel.svenska.domain.quiz.step.QuizStepEvent
import de.ywegel.svenska.domain.quiz.step.TypedForms
import de.ywegel.svenska.domain.quiz.step.reviews
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Runs one quiz session: it hands the user's actions to the state machine and saves the reviews of each card it leaves.
 * The text being typed stays in the screen until it is checked.
 */
@HiltViewModel
class QuizRunViewModel @Inject constructor(
    private val startQuizSession: StartQuizSessionUseCase,
    private val createAnswerChecker: CreateAnswerCheckerUseCase,
    private val submitReview: SubmitReviewUseCase,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {
    private val _state = MutableStateFlow<QuizRunState>(QuizRunState.Loading)
    val state: StateFlow<QuizRunState> = _state.asStateFlow()

    private var checker: AnswerChecker? = null

    // A repeat can be saved while the review of its first answer is still being saved, and both load the same card
    private val saveMutex = Mutex()

    init {
        viewModelScope.launch {
            val (items, checker) = withContext(ioDispatcher) {
                coroutineScope {
                    val checker = async { createAnswerChecker() }
                    startQuizSession(now()) to checker.await()
                }
            }
            this@QuizRunViewModel.checker = checker
            dispatch(QuizRunEvent.Loaded(QuizSession(items), now()))
        }
    }

    fun onCheckTranslation(typed: String) = onStep(QuizStepEvent.CheckTranslation(typed, now()))

    fun onCheckForms(typed: TypedForms) = onStep(QuizStepEvent.CheckForms(typed, now()))

    fun onRevealAnswer() = onStep(QuizStepEvent.RevealAnswer(now()))

    fun onRevealForms() = onStep(QuizStepEvent.RevealForms(now()))

    fun onOverride(override: RatingOverride) = onStep(QuizStepEvent.Override(override))

    fun onUndoOverride() = onStep(QuizStepEvent.UndoOverride)

    /** Leaves the current card, after its result or intro, and saves its reviews. */
    fun onNext() {
        val done = _state.value as? QuizRunState.Running ?: return
        if (dispatch(QuizRunEvent.CardDone(now()))) save(done.step.reviews)
    }

    fun onContinue() {
        dispatch(QuizRunEvent.Continue(now()))
    }

    fun onFinish() {
        dispatch(QuizRunEvent.Finish)
    }

    // However the screen is left, the card shown keeps what was answered so far, e.g. the translation above the forms
    override fun onCleared() {
        (_state.value as? QuizRunState.Running)?.let { save(it.step.reviews) }
    }

    private fun onStep(event: QuizStepEvent) {
        dispatch(QuizRunEvent.Step(event))
    }

    /** Moves to the next state, `false` if the current one doesn't take the [event], e.g. after a double tap. */
    private fun dispatch(event: QuizRunEvent): Boolean {
        val checker = checker ?: return false
        val next = _state.value.on(event, checker) ?: return false
        _state.value = next
        return true
    }

    // The app scope, so that leaving the screen doesn't cancel a save
    private fun save(reviews: List<Review>) {
        if (reviews.isEmpty()) return
        applicationScope.launch(ioDispatcher) {
            saveMutex.withLock { reviews.forEach { submitReview(it) } }
        }
    }

    // The review log stores milliseconds, see FsrsColumns
    private fun now(): Instant = Instant.fromEpochMilliseconds(clock.now().toEpochMilliseconds())
}
