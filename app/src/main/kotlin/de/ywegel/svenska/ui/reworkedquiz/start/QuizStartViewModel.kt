package de.ywegel.svenska.ui.reworkedquiz.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.ywegel.svenska.di.IoDispatcher
import de.ywegel.svenska.domain.quiz.session.PreviewQuizSessionUseCase
import de.ywegel.svenska.domain.quiz.session.QuizSessionPreview
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Instant

@HiltViewModel
class QuizStartViewModel @Inject constructor(
    private val previewQuizSession: PreviewQuizSessionUseCase,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow<QuizStartState>(QuizStartState.Loading)
    val state: StateFlow<QuizStartState> = _state.asStateFlow()

    /** Loads the preview again, e.g. after a session. The last preview stays shown until then. */
    fun refresh() {
        viewModelScope.launch(ioDispatcher) {
            val now = Clock.System.now()
            _state.value = previewQuizSession(now).toStartState(now)
        }
    }
}

internal fun QuizSessionPreview.toStartState(now: Instant): QuizStartState = when (this) {
    is QuizSessionPreview.Ready -> QuizStartState.Ready(
        dueCount = dueCount,
        newWordsToday = newWordsCount,
        newFormsToday = newFormsCount,
        estimatedMinutes = estimatedMinutes,
        backlogCount = backlogCount,
        poolWaitingCount = queuedCount,
        dueForecast = dueForecast,
    )

    is QuizSessionPreview.NothingDue -> QuizStartState.NothingDue(
        nextDueIn = nextDue?.let { it - now },
        dueTomorrowCount = dueTomorrowCount,
        isPoolEmpty = isPoolEmpty,
    )
}
