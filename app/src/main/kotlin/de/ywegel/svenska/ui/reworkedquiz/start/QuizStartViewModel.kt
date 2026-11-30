package de.ywegel.svenska.ui.reworkedquiz.start

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.ywegel.svenska.di.IoDispatcher
import de.ywegel.svenska.domain.quiz.session.PreviewQuizSessionUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Clock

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
            _state.value = QuizStartState.Loaded(previewQuizSession(Clock.System.now()))
        }
    }
}
