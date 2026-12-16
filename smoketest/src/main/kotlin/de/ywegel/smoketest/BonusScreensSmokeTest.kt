package de.ywegel.smoketest

import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Opens every bonus screen from the bottom of the containers screen and returns from it. */
@RunWith(Parameterized::class)
class BonusScreensSmokeTest(
    private val buttonLabel: String,
    private val textOnScreen: String,
) {

    @get:Rule
    val noCrash = NoCrashRule()

    private val robot = SvenskaRobot()

    @Test
    fun bonusScreenOpensFromTheContainersAndReturns() {
        // Given
        robot.clearDataAndSkipToContainers()

        // When
        robot.tapIconAbove(buttonLabel)
        robot.assertShowsDescription("Navigate up")
        robot.assertShows(textOnScreen)
        robot.navigateUp()

        // Then
        robot.assertShows("Svensk ordbok")
    }

    companion object {
        // Favorites and Pronunciation are titled like their button. The "Navigate up" check above makes
        // sure the containers screen with that button is gone before their title counts.
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun bonusScreens() = listOf(
            arrayOf("Numbers", "Numbers 1–23"),
            arrayOf("Favorites", "Favorites"),
            arrayOf("Pronunciation", "Pronunciation"),
            arrayOf("Quiz", "Shuffle words"),
            arrayOf("Word Groups", "Swedish Genders"),
        )
    }
}
