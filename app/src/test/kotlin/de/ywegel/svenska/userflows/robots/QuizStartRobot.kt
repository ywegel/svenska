package de.ywegel.svenska.userflows.robots

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import de.ywegel.svenska.R

class QuizStartRobot(composeRule: AndroidComposeTestRule<*, *>) : Robot(composeRule) {

    // Other screens are titled "Quiz" too, but only this one leads to free practice, due cards or not
    fun assertQuizStartIsVisible() {
        assertEventuallyDisplayed(hasText(string(R.string.reworkedQuiz_start_title)))
        assertEventuallyExists(hasText(string(R.string.reworkedQuiz_free_practice)))
    }

    fun start() = clickOnText(string(R.string.reworkedQuiz_start_action))

    fun openPool() = scrollToAndClickOnText(string(R.string.reworkedQuiz_pool_title))

    fun openFormsToCheck() = scrollToAndClickOnText(string(R.string.reworkedQuiz_start_check_forms))

    // The entry on the start screen has the same text as the title of the pool
    fun assertPoolIsOpen() {
        waitUntilGone(hasText(string(R.string.reworkedQuiz_free_practice)))
        assertEventuallyDisplayed(hasText(string(R.string.reworkedQuiz_pool_title)))
    }

    fun openSettings() = clickOnDescription(R.string.reworkedQuiz_settings_title)

    // The sheet opens halfway on Robolectric's small screen, so the backlog limit is below the fold
    fun assertSettingsAreShown() {
        assertEventuallyDisplayed(hasText(string(R.string.reworkedQuiz_settings_new_per_day)))
        assertEventuallyExists(hasText(string(R.string.reworkedQuiz_settings_backlog_limit)))
    }

    // At the bottom, below the cards of the day
    fun openFreePractice() = scrollToAndClickOnText(string(R.string.reworkedQuiz_free_practice))
}
