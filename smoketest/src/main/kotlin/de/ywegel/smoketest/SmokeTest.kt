package de.ywegel.smoketest

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opens the minified, release-like `smoke` build and walks through the main features. Only checks
 * that each screen opens (by its title or another stable text) and that nothing crashes.
 */
@RunWith(AndroidJUnit4::class)
class SmokeTest {

    @get:Rule
    val noCrash = NoCrashRule()

    private val robot = SvenskaRobot()

    @Test
    fun newUserGoesThroughOnboardingAndPrivacyConsentToTheContainers() {
        // Given
        robot.clearDataAndLaunch()

        // When
        robot.assertShows("Introduction")
        robot.assertShows("Welcome")
        robot.tap("Next")
        robot.assertShows("Additionally functionality")
        robot.tap("Next")
        robot.assertShows("Word Groups")
        robot.tap("Next")
        robot.assertShows("Extracting words")
        robot.tap("Next")
        robot.assertShows("Vocabulary Importer")
        robot.tap("Let’s go!")

        robot.assertShows("Privacy policy update")
        robot.tap("Continue")
        robot.assertShows("Send diagnostics?")
        robot.tap("No, thanks")

        // Then
        robot.assertGone("Send diagnostics?")
        robot.assertShows("Svensk ordbok")
    }
}
