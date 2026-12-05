package de.ywegel.svenska.userflows.robots

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction

@OptIn(ExperimentalTestApi::class)
abstract class Robot(protected val composeRule: AndroidComposeTestRule<*, *>) {

    protected fun string(@StringRes id: Int, vararg args: Any): String = composeRule.activity.getString(id, *args)

    protected fun quantityString(@PluralsRes id: Int, quantity: Int): String =
        composeRule.activity.resources.getQuantityString(id, quantity, quantity)

    protected fun clickOnText(text: String) = clickOn(hasText(text))

    protected fun scrollToAndClickOnText(text: String) = scrollToAndClickOn(hasText(text))

    // Clicks through the semantics action: scrolled to the bottom edge, a touch could hit a floating action button
    protected fun scrollToAndClickOn(matcher: SemanticsMatcher) {
        waitUntilExists(matcher)
        composeRule.onNode(matcher).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }

    protected fun clickOnDescription(@StringRes id: Int, vararg args: Any) =
        clickOn(hasContentDescription(string(id, *args)))

    protected fun assertEventuallyDisplayed(matcher: SemanticsMatcher) {
        waitUntilExists(matcher)
        composeRule.onNode(matcher).assertIsDisplayed()
    }

    // Also for content below the fold, e.g. on Robolectric's small default screen, without scrolling to it
    protected fun assertEventuallyExists(matcher: SemanticsMatcher) = waitUntilExists(matcher)

    protected fun assertDoesNotExist(matcher: SemanticsMatcher) {
        composeRule.onNode(matcher).assertDoesNotExist()
    }

    protected fun waitUntilGone(matcher: SemanticsMatcher) {
        composeRule.waitUntilDoesNotExist(matcher, TIMEOUT_MS)
    }

    fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
    }

    // Waits like every click, e.g. for a button that shows once a Room query is done
    protected fun clickOn(matcher: SemanticsMatcher) {
        waitUntilExists(matcher)
        composeRule.onNode(matcher).performClick()
    }

    // Room queries and navigation events run on Dispatchers.IO, which waitForIdle does not track. Unlike a plain
    // waitUntil, a timeout names the matcher.
    private fun waitUntilExists(matcher: SemanticsMatcher) {
        composeRule.waitUntilAtLeastOneExists(matcher, TIMEOUT_MS)
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
