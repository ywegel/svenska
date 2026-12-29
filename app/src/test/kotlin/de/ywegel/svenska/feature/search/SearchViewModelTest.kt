package de.ywegel.svenska.feature.search

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import assertk.all
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.doesNotContain
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import de.ywegel.svenska.data.model.OnlineSearchType
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.containers
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.data.preferences.keys.SearchPreferenceKeys
import de.ywegel.svenska.data.preferences.keys.addLastSearchedItem
import de.ywegel.svenska.domain.ToggleVocabularyFavoriteUseCase
import de.ywegel.svenska.domain.quiz.QueueToPoolUseCase
import de.ywegel.svenska.domain.quiz.ToggleVocabularyPoolUseCase
import de.ywegel.svenska.fakes.QuizPoolRepositoryFake
import de.ywegel.svenska.fakes.UserPreferencesManagerFake
import de.ywegel.svenska.fakes.VocabularyRepositoryFake
import de.ywegel.svenska.ui.search.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import strikt.api.expectThat
import strikt.assertions.containsExactly
import strikt.assertions.isEmpty
import strikt.assertions.isEqualTo

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private lateinit var viewModel: SearchViewModel
    private lateinit var fakeRepo: VocabularyRepositoryFake
    private lateinit var fakeQuizPoolRepo: QuizPoolRepositoryFake
    private lateinit var fakePrefs: UserPreferencesManagerFake
    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = VocabularyRepositoryFake()
        fakePrefs = UserPreferencesManagerFake()
        fakeQuizPoolRepo = QuizPoolRepositoryFake()
        viewModel = createViewModel()
    }

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) = SearchViewModel(
        savedStateHandle = savedStateHandle,
        containerRepository = fakeRepo,
        searchRepository = fakeRepo,
        quizPoolRepository = fakeQuizPoolRepo,
        toggleVocabularyPoolUseCase = ToggleVocabularyPoolUseCase(
            queueToPool = QueueToPoolUseCase(fakeQuizPoolRepo),
            quizPoolRepository = fakeQuizPoolRepo,
        ),
        userPreferencesManager = fakePrefs,
        ioDispatcher = testDispatcher,
        toggleVocabularyFavoriteUseCase = ToggleVocabularyFavoriteUseCase(
            repository = fakeRepo,
            ioDispatcher = testDispatcher,
        ),
    )

    /** The search opened from inside container 1, with a matching word in container 1 and in container 2. */
    private fun createContainerSearch(): SearchViewModel {
        fakeRepo = VocabularyRepositoryFake(
            initialVocabulary = listOf(
                vocabulary(id = 1, word = "hund", containerId = 1),
                vocabulary(id = 2, word = "hundra", containerId = 2),
            ),
            initialContainers = containers(),
        )
        return createViewModel(SavedStateHandle(mapOf("containerId" to 1)))
    }

    @AfterEach
    fun cleanUp() {
        Dispatchers.resetMain()
    }

    @Test
    fun `updateSearchQuery updates internal state`() = runTest(testDispatcher) {
        viewModel.updateSearchQuery("hund")
        assertThat(viewModel.searchQuery.value).isEqualTo("hund")
    }

    @Test
    fun `onSearch adds query to last searched items`() = runTest(testDispatcher) {
        // Given
        val query = "hund"

        // When
        viewModel.onSearch(query)
        advanceUntilIdle()

        // Then
        val items = viewModel.uiState.value.lastSearchedItems
        assertThat(items).containsExactly(query)
    }

    @Test
    fun `onSearch maintains only 5 last searched items`() = runTest(testDispatcher) {
        repeat(9) { viewModel.onSearch("word$it") }

        advanceUntilIdle()

        val items = viewModel.uiState.value.lastSearchedItems
        assertThat(items).all {
            hasSize(8)
            containsExactlyInAnyOrder("word1", "word2", "word3", "word4", "word5", "word6", "word7", "word8")
            doesNotContain("word0")
        }
    }

    @Test
    fun `onSearch saves last searched items in preferences`() = runTest(testDispatcher) {
        val testQuery = "katt"

        fakePrefs.flow(SearchPreferenceKeys.LastSearchedItems).test {
            skipItems(1) // initial state

            viewModel.onSearch(testQuery)
            advanceUntilIdle()

            val updated = awaitItem()

            assertThat(updated).containsExactlyInAnyOrder("katt")
        }
    }

    @Test
    fun `vocabularyFlow emits correct vocab after query update`() = runTest(testDispatcher) {
        fakeRepo.bulkInsertVocabularies(
            Vocabulary(
                word = "hund",
                translation = "dog",
                containerId = 1,
            ),
        )

        // When
        viewModel.updateSearchQuery("hund")
        advanceUntilIdle()

        // Then
        viewModel.vocabularyWithPoolStatesFlow.test {
            expectThat(awaitItem()).isEmpty()

            viewModel.updateSearchQuery("hund")

            val result = awaitItem()
            expectThat(result.single().vocabulary.word).isEqualTo("hund")
        }
    }

    @Test
    fun `search from a container only finds words of this container`() = runTest(testDispatcher) {
        // Given
        viewModel = createContainerSearch()

        // When
        viewModel.updateSearchQuery("hund")

        // Then
        viewModel.vocabularyWithPoolStatesFlow.test {
            expectThat(awaitItem()).isEmpty()
            expectThat(awaitItem().map { it.vocabulary.id }).containsExactly(1)
        }
    }

    @Test
    fun `removeContainerFilter searches in all containers and keeps the query`() = runTest(testDispatcher) {
        // Given
        viewModel = createContainerSearch()
        viewModel.updateSearchQuery("hund")

        viewModel.vocabularyWithPoolStatesFlow.test {
            skipItems(2) // initial state and the words of the container

            // When
            viewModel.removeContainerFilter()

            // Then
            expectThat(awaitItem().map { it.vocabulary.id }).containsExactly(1, 2)
            expectThat(viewModel.searchQuery.value).isEqualTo("hund")
        }
    }

    @Test
    fun `containerName is the name of the container until the filter is removed`() = runTest(testDispatcher) {
        // Given
        viewModel = createContainerSearch()

        viewModel.containerName.test {
            expectThat(awaitItem()).isEqualTo(null)
            expectThat(awaitItem()).isEqualTo("Chapter 1")

            // When
            viewModel.removeContainerFilter()

            // Then
            expectThat(awaitItem()).isEqualTo(null)
        }
    }

    @Test
    fun `observePreferences updates last searched items`() = runTest(testDispatcher) {
        viewModel.uiState.test {
            skipItems(1) // initial state

            fakePrefs.addLastSearchedItem("älg")
            fakePrefs.addLastSearchedItem("fisk")

            val updated = awaitItem()
            assertThat(updated.lastSearchedItems).containsExactlyInAnyOrder("älg", "fisk")

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observePreferences updates the online search type`() = runTest(testDispatcher) {
        fakePrefs.update(SearchPreferenceKeys.OnlineRedirectType, OnlineSearchType.Pons)
        advanceUntilIdle()

        expectThat(viewModel.uiState.value.onlineSearchType).isEqualTo(OnlineSearchType.Pons)
    }

    @Test
    fun `onSearch ignores duplicates`() = runTest {
        repeat(5) { viewModel.onSearch("same") }
        viewModel.onSearch("same")
        advanceUntilIdle()
        viewModel.uiState.test {
            val emission = awaitItem()
            expectThat(emission.lastSearchedItems.size).isEqualTo(1)
            expectThat(emission.lastSearchedItems).containsExactly("same")
        }
    }
}
