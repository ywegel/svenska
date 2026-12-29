package de.ywegel.svenska.userflows.robots

import androidx.annotation.StringRes
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import de.ywegel.svenska.R

class SearchRobot(composeRule: AndroidComposeTestRule<*, *>) : Robot(composeRule) {

    private val removeFilterIcon = hasContentDescription(string(R.string.accessibility_search_remove_container_filter))

    fun enterQuery(query: String) = composeRule.onNode(hasSetTextAction()).performTextInput(query)

    fun submitQuery() = composeRule.onNode(hasSetTextAction()).performImeAction()

    fun clickRecentSearch(query: String) = clickOnText(query)

    fun assertRecentSearchIsShown(query: String) {
        assertEventuallyDisplayed(hasText(string(R.string.search_recent_searches)))
        assertEventuallyDisplayed(hasText(query))
    }

    fun assertOnlineSearchIsShown(@StringRes provider: Int) =
        assertEventuallyDisplayed(hasText(string(R.string.search_online_provider, string(provider))))

    fun assertQueryIs(query: String) = assertEventuallyDisplayed(hasSetTextAction() and hasText(query))

    fun scrollToWord(word: String) {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(word))
    }

    fun clickWord(word: String) = clickOnText(word)

    fun removeContainerFilter() = clickOnDescription(R.string.accessibility_search_remove_container_filter)

    fun assertContainerFilterIs(containerName: String) =
        assertEventuallyDisplayed(hasText(containerName) and removeFilterIcon)

    fun assertNoContainerFilter() = assertDoesNotExist(removeFilterIcon)

    fun assertWordIsVisible(word: String) = assertEventuallyDisplayed(hasText(word))

    fun assertWordIsNotListed(word: String) = assertDoesNotExist(hasText(word))
}
