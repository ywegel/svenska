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

    @Test
    fun vocabularyFileOpenedFromAnotherAppIsImportedAsNewContainers() {
        // Given
        robot.clearDataAndSkipToContainers()

        // When
        robot.openFileInApp("smoke-vocabulary.json", mimeType = "application/json")
        robot.assertShows("Found 8 words in 2 chapters.")
        robot.tap("Proceed")
        robot.assertShows("8 words imported!")
        robot.tap("Exit")
        // The importer lives in the settings, so the deep link puts them below it on the back stack
        robot.assertShows("Settings")
        robot.navigateUp()

        // Then
        robot.assertShows("Smoke Chapter A")
        robot.assertShows("Smoke Chapter B")
    }
}
