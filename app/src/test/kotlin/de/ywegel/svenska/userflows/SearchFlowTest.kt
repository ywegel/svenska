package de.ywegel.svenska.userflows

import com.ramcosta.composedestinations.generated.destinations.SearchScreenDestination
import dagger.hilt.android.testing.HiltAndroidTest
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.VocabularyContainer
import de.ywegel.svenska.data.model.WordGroup
import org.junit.Test

@HiltAndroidTest
class SearchFlowTest : UserFlowTest() {

    @Test
    fun `removing the container filter shows the words of all containers from the top`() {
        // Given
        val container = givenTwoContainersWithMatchingWords()
        launchApp(SearchScreenDestination(containerId = container.id))
        search {
            assertContainerFilterIs("Animals")
            enterQuery("hund")
            assertWordIsVisible("hund1")
            assertWordIsNotListed("hundra")
            scrollToWord("hund30")
        }

        // When
        search { removeContainerFilter() }

        // Then
        search {
            assertWordIsVisible("hundra")
            assertNoContainerFilter()
            assertQueryIs("hund")
        }
    }

    @Test
    fun `the list keeps its position when returning from the edit screen`() {
        // Given
        val container = givenTwoContainersWithMatchingWords()
        launchApp(SearchScreenDestination(containerId = container.id))
        search {
            enterQuery("hund")
            assertWordIsVisible("hund1")
            scrollToWord("hund30")
        }

        // When
        search { clickWord("hund30") }
        vocabularyDetail { clickEdit() }
        addEdit {
            assertIsEditing("hund30")
            close()
        }

        // Then
        search {
            // The detail sheet of "hund30" is still open and shows the word a second time
            assertWordIsVisible("hund29")
            assertWordIsNotListed("hund1")
        }
    }

    @Test
    fun `a global search has no container filter`() {
        // Given
        givenTwoContainersWithMatchingWords()

        // When
        launchApp(SearchScreenDestination(containerId = null))
        search { enterQuery("hund") }

        // Then
        search {
            assertWordIsVisible("hundra")
            assertWordIsVisible("hund1")
            assertNoContainerFilter()
        }
    }

    @Test
    fun `a submitted search can be repeated from the recent searches`() {
        // Given
        launchApp(SearchScreenDestination(containerId = null))
        search {
            enterQuery("hund")
            submitQuery()
            pressBack() // clears the query
            assertRecentSearchIsShown("hund")
        }

        // When
        search { clickRecentSearch("hund") }

        // Then
        search { assertQueryIs("hund") }
    }

    @Test
    fun `the online search names its provider`() {
        // When
        launchApp(SearchScreenDestination(containerId = null))
        search { enterQuery("hund") }

        // Then
        search { assertOnlineSearchIsShown(R.string.search_base_url_dict_cc) }
    }

    /** "hundra" in the first container is above "hund1" to "hund30" of the returned second one in a global search. */
    private fun givenTwoContainersWithMatchingWords(): VocabularyContainer {
        val numbers = givenContainer(name = "Numbers")
        givenVocabulary(numbers, word = "hundra", translation = "hundred", wordGroup = WordGroup.Other)

        val animals = givenContainer(name = "Animals")
        repeat(30) {
            givenVocabulary(animals, word = "hund${it + 1}", translation = "dog", wordGroup = WordGroup.Other)
        }
        return animals
    }
}
