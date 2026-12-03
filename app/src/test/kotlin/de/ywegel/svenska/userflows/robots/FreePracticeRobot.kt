package de.ywegel.svenska.userflows.robots

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import de.ywegel.svenska.R

class FreePracticeRobot(composeRule: AndroidComposeTestRule<*, *>) : Robot(composeRule) {

    fun assertNoWordsAreFound() = assertEventuallyDisplayed(hasText(string(R.string.groupQuiz_empty_description)))
}
