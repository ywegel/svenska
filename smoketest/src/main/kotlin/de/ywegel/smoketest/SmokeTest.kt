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

    @Test
    fun wordSwipedIntoThePoolIsLearnedInTheNewQuiz() {
        // Given
        robot.clearDataAndSkipToContainers()
        robot.importSmokeVocabulary()
        robot.tap("Smoke Chapter A")
        robot.swipeIntoQuizPool("snygg")
        robot.navigateUp()

        // When
        robot.tapDescription("Start the new quiz")
        robot.assertShows("1 waiting · 0 active")
        robot.tap("Start")
        robot.assertShows("snygg")
        robot.tap("Got it")
        robot.assertShows("SV → DE")
        robot.typeText("pretty")
        robot.tap("Check")
        robot.assertShows("Good")
        robot.tap("Next")
        robot.assertShows("All done")
        robot.tap("Done")

        // Then
        robot.assertShows("All done for today")
        robot.assertShows("0 waiting · 1 active")
    }

    @Test
    fun wordEditedFromTheWordListIsSavedThere() {
        // Given
        robot.clearDataAndSkipToContainers()
        robot.importSmokeVocabulary()
        robot.tap("Smoke Chapter A")

        // When
        robot.tap("snygg")
        robot.tap("Edit")
        robot.assertShows("Editing snygg")
        robot.replaceText("snygg", "vacker")
        robot.hideKeyboard()
        robot.tapDescription("Save Vocabulary")

        // Then
        robot.assertShows("Smoke Chapter A")
        robot.assertShows("vacker")
        robot.assertGone("snygg")
    }

    @Test
    fun searchInAContainerFindsWordsOfAllContainersOnceItsFilterIsRemoved() {
        // Given
        robot.clearDataAndSkipToContainers()
        robot.importSmokeVocabulary()
        robot.tap("Smoke Chapter A")
        robot.assertGone("Svensk ordbok")
        robot.tapDescription("Search")
        robot.typeText("to")
        robot.assertShows("Smoke Chapter A")
        robot.assertShows("to move")
        robot.assertGone("to consider")

        // When
        robot.tapDescription("Remove container filter")

        // Then
        robot.assertShows("to consider")
        robot.assertShows("to move")
        robot.assertGone("Smoke Chapter A")
    }

    @Test
    fun licensesOpenFromTheSettings() {
        // Given
        robot.clearDataAndSkipToContainers()
        robot.tapDescription("Open settings")
        robot.assertShows("Settings")

        // When
        robot.scrollTo("Licenses").click()

        // Then
        robot.assertShows("AboutLibraries Core Library")
    }

    @Test
    fun privacySettingsOpenFromTheSettings() {
        // Given
        robot.clearDataAndSkipToContainers()
        robot.tapDescription("Open settings")
        robot.assertShows("Settings")

        // When
        robot.scrollTo("Privacy").click()

        // Then
        robot.assertShows("Send diagnostics")
    }
}
