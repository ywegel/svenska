package de.ywegel.svenska.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramcosta.composedestinations.generated.navArgs
import dagger.hilt.android.lifecycle.HiltViewModel
import de.ywegel.svenska.data.ContainerRepository
import de.ywegel.svenska.data.QuizPoolRepository
import de.ywegel.svenska.data.SearchRepository
import de.ywegel.svenska.data.model.OnlineSearchType
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.VocabularyPoolState
import de.ywegel.svenska.data.preferences.UserPreferencesManager
import de.ywegel.svenska.data.preferences.keys.SearchPreferenceKeys
import de.ywegel.svenska.data.preferences.keys.addLastSearchedItem
import de.ywegel.svenska.di.IoDispatcher
import de.ywegel.svenska.domain.ToggleVocabularyFavoriteUseCase
import de.ywegel.svenska.domain.quiz.ToggleVocabularyPoolUseCase
import de.ywegel.svenska.ui.common.WhileUiSubscribed
import de.ywegel.svenska.ui.common.vocabulary.VocabularyListCallbacks
import de.ywegel.svenska.ui.detail.VocabularyDetailState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Clock

// The constructor lists what Hilt injects
@Suppress("detekt:LongParameterList")
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val toggleVocabularyFavoriteUseCase: ToggleVocabularyFavoriteUseCase,
    private val toggleVocabularyPoolUseCase: ToggleVocabularyPoolUseCase,
    private val containerRepository: ContainerRepository,
    private val searchRepository: SearchRepository,
    private val quizPoolRepository: QuizPoolRepository,
    private val userPreferencesManager: UserPreferencesManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel(), VocabularyListCallbacks {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState = _uiState.asStateFlow()

    private val _containerId = MutableStateFlow(savedStateHandle.navArgs<SearchScreenNavArgs>().containerId)

    /** The container the search is limited to, or null for the global search in all containers */
    val containerId = _containerId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val containerName = _containerId
        .mapLatest { id -> id?.let { containerRepository.getContainerById(it)?.name } }
        .stateIn(
            scope = viewModelScope,
            started = WhileUiSubscribed,
            initialValue = null,
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val vocabularyWithPoolStatesFlow = quizPoolRepository.withPoolStates(
        combine(_searchQuery, _containerId, ::Pair).flatMapLatest { (query, containerId) ->
            searchRepository.searchVocabularies(query = query, containerId = containerId)
        },
    ).stateIn(
        scope = viewModelScope,
        started = WhileUiSubscribed,
        initialValue = emptyList(),
    )

    init {
        observePreferences()
    }

    /**
     * Invoked, everytime the users input changes in the search field
     **/
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Invoked, when the user clicks the submit button in the search field or on the keyboard
     **/
    fun onSearch(query: String) {
        _searchQuery.value = query

        viewModelScope.launch(ioDispatcher) {
            userPreferencesManager.addLastSearchedItem(query)
        }
    }

    /**
     * Switches the search source from one container to all containers.
     **/
    fun removeContainerFilter() {
        _containerId.value = null
    }

    override fun onVocabularyClick(vocabulary: Vocabulary, showContainerInformation: Boolean) {
        _uiState.update {
            it.copy(
                detailViewState = VocabularyDetailState.Visible(
                    selectedVocabulary = vocabulary,
                    selectedVocabularyContainer = null,
                ),
            )
        }
        if (showContainerInformation) {
            viewModelScope.launch {
                val container = containerRepository.getContainerById(vocabulary.containerId)
                _uiState.update { state ->
                    val detail = state.detailViewState
                    if (detail is VocabularyDetailState.Visible && detail.selectedVocabulary.id == vocabulary.id) {
                        state.copy(detailViewState = detail.copy(selectedVocabularyContainer = container))
                    } else {
                        state
                    }
                }
            }
        }
    }

    override fun onDismissVocabularyDetail() {
        _uiState.update {
            it.copy(
                detailViewState = VocabularyDetailState.Hidden,
            )
        }
    }

    override fun toggleFavorite(vocabularyId: Int, isFavorite: Boolean) {
        viewModelScope.launch {
            toggleVocabularyFavoriteUseCase(vocabularyId, isFavorite)
        }
    }

    override fun togglePool(vocabulary: Vocabulary, poolState: VocabularyPoolState) {
        viewModelScope.launch {
            toggleVocabularyPoolUseCase(vocabulary, poolState, Clock.System.now())
        }
    }

    private fun observePreferences() = viewModelScope.launch(ioDispatcher) {
        launch {
            userPreferencesManager.flow(SearchPreferenceKeys.LastSearchedItems).collect { value ->
                _uiState.update {
                    it.copy(lastSearchedItems = value)
                }
            }
        }
        launch {
            userPreferencesManager.flow(SearchPreferenceKeys.OnlineRedirectType).collect { value ->
                _uiState.update {
                    it.copy(onlineSearchType = value)
                }
            }
        }
    }
}

data class SearchUiState(
    val lastSearchedItems: List<String> = emptyList(),
    val showOnlineRedirectFirst: Boolean = false,
    val onlineSearchType: OnlineSearchType? = null,
    val detailViewState: VocabularyDetailState = VocabularyDetailState.Hidden,
)
