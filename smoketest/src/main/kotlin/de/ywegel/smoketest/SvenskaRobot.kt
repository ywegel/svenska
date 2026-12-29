package de.ywegel.smoketest

import android.content.Intent
import android.widget.EditText
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import java.io.File

const val APP_PACKAGE = "de.ywegel.svenska"

private const val LAUNCH_TIMEOUT_MS = 15_000L
private const val FIRST_LAUNCH_TIMEOUT_MS = 5_000L
private const val UI_TIMEOUT_MS = 5_000L

/** About 5ms each, a quick but not flung swipe. */
private const val SWIPE_STEPS = 20

/** Shared through the FileProvider declared in the manifest, see res/xml/smoke_file_paths.xml */
private const val SHARED_FILES_DIR = "smoke"

/**
 * Drives the app under test from the outside, the way a user would. Every lookup waits for the
 * element and fails with the missing text, so a test reads as a list of steps.
 */
// TODO: Split this robot up per screen (e.g. OnboardingRobot, ContainerRobot) once it grows beyond
//  a handful of app-specific steps, so each robot stays small and readable.
class SvenskaRobot {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)

    /** Wipes all data and settings of the app, then starts it, so it behaves like a fresh install. */
    fun clearDataAndLaunch() {
        device.executeShellCommand("pm clear $APP_PACKAGE")
        launch()
    }

    /** Same as clearDataAndLaunch, but also skips onboarding and declines crash reporting. */
    fun clearDataAndSkipToContainers() {
        clearDataAndLaunch()
        tap("Skip")
        tap("Continue")
        tap("No, thanks")
        // The consent is only saved once the sheet is gone, stopping the app earlier would lose it
        assertGone("Send diagnostics?")
        assertShows("Svensk ordbok")
    }

    /**
     * Opens a file from the test's assets in the app, the way another app (e.g. a file manager)
     * would: as a content:// URI with a temporary read permission. The app is stopped first, so it
     * cold starts on the file.
     */
    fun openFileInApp(assetName: String, mimeType: String) {
        device.executeShellCommand("am force-stop $APP_PACKAGE")

        val context = instrumentation.context
        val file = File(context.cacheDir, "$SHARED_FILES_DIR/$assetName").apply {
            parentFile?.mkdirs()
            context.assets.open(assetName).use { input -> outputStream().use(input::copyTo) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mimeType)
            .setPackage(APP_PACKAGE)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        startAndAwaitApp(intent)
    }

    /** Imports the chapters "Smoke Chapter A" and "Smoke Chapter B" and returns to the containers screen. */
    fun importSmokeVocabulary() {
        openFileInApp("smoke-vocabulary.json", mimeType = "application/json")
        tap("Proceed")
        tap("Exit")
        // The importer lives in the settings, so the deep link puts them below it on the back stack
        assertShows("Settings")
        navigateUp()
        assertShows("Svensk ordbok")
    }

    /** Swipes the row of [word] in a word list towards the start, which adds it to the quiz pool. */
    fun swipeIntoQuizPool(word: String) {
        val row = assertShows(word).visibleBounds
        // Starts away from the screen edge, an edge swipe would be the system back gesture
        val width = device.displayWidth
        device.swipe(width * 9 / 10, row.centerY(), width / 10, row.centerY(), SWIPE_STEPS)
        assertShowsDescription("Waiting in the quiz pool")
    }

    /** Types into the text field that has the focus, e.g. the answer field of the quiz or the search field. */
    fun typeText(text: String) {
        checkNotNull(device.wait(Until.findObject(By.focused(true).clazz(EditText::class.java)), UI_TIMEOUT_MS)) {
            "Expected a focused text field, but none appeared within ${UI_TIMEOUT_MS}ms"
        }.text = text
    }

    /** Replaces the whole content of the text field that currently shows [currentText]. */
    fun replaceText(currentText: String, newText: String) {
        checkNotNull(device.wait(Until.findObject(By.text(currentText).clazz(EditText::class.java)), UI_TIMEOUT_MS)) {
            "Expected a text field with \"$currentText\", but none appeared within ${UI_TIMEOUT_MS}ms"
        }.text = newText
    }

    /** The keyboard can cover buttons at the bottom, e.g. floating action buttons. */
    fun hideKeyboard() {
        // Pressing back without a keyboard would leave the screen instead
        if ("mInputShown=true" in device.executeShellCommand("dumpsys input_method")) {
            device.pressBack()
        }
    }

    fun launch() {
        val context = instrumentation.context
        val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(APP_PACKAGE)) {
            "$APP_PACKAGE is not installed"
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startAndAwaitApp(intent)
    }

    /**
     * Starts the app a second time if no window shows up: "pm clear" returns before the system is done
     * stopping the app, so a late force-stop can remove the activity that was just started.
     */
    private fun startAndAwaitApp(intent: Intent) {
        instrumentation.context.startActivity(intent)
        if (appShowsWindowWithin(FIRST_LAUNCH_TIMEOUT_MS)) return

        instrumentation.context.startActivity(intent)
        assertTrue(
            "Expected $APP_PACKAGE to show a window, but it did not, even after starting it a second time",
            appShowsWindowWithin(LAUNCH_TIMEOUT_MS),
        )
    }

    private fun appShowsWindowWithin(timeoutMs: Long): Boolean =
        device.wait(Until.hasObject(By.pkg(APP_PACKAGE).depth(0)), timeoutMs)

    fun assertShows(text: String): UiObject2 = checkNotNull(
        device.wait(Until.findObject(By.text(text)), UI_TIMEOUT_MS),
    ) { "Expected \"$text\" on screen, but it did not appear within ${UI_TIMEOUT_MS}ms" }

    /**
     * Like [assertShows], but scrolls down the scrollable content until [text] shows. For long screens like
     * the settings, whose lower entries are off screen on small devices.
     */
    fun scrollTo(text: String): UiObject2 {
        // A screen transition still shows the previous screen's scrollable content, which goes stale
        device.waitForIdle()
        device.findObject(By.text(text))?.let { return it }
        val scrollable = checkNotNull(device.wait(Until.findObject(By.scrollable(true)), UI_TIMEOUT_MS)) {
            "Expected \"$text\" or scrollable content on screen, but neither appeared within ${UI_TIMEOUT_MS}ms"
        }
        return checkNotNull(scrollable.scrollUntil(Direction.DOWN, Until.findObject(By.text(text)))) {
            "Expected \"$text\" on screen, but it did not appear when scrolling down"
        }
    }

    fun tap(text: String) {
        assertShows(text).click()
    }

    /**
     * Taps the icon button above the [label], for buttons whose icon has no content description and
     * whose label is not clickable itself, like the bonus buttons on the containers screen.
     */
    fun tapIconAbove(label: String) {
        val labelBounds = assertShows(label).visibleBounds
        val button = device.findObjects(By.clickable(true))
            .filter { it.visibleBounds.bottom <= labelBounds.top }
            .filter { it.visibleBounds.centerX() in labelBounds.left..labelBounds.right }
            .maxByOrNull { it.visibleBounds.bottom }
        checkNotNull(button) { "Expected a clickable icon above \"$label\", but there is none" }.click()
    }

    /** For elements without text, like icon buttons: finds them by their content description. */
    fun assertShowsDescription(description: String): UiObject2 = checkNotNull(
        device.wait(Until.findObject(By.desc(description)), UI_TIMEOUT_MS),
    ) { "Expected an element described as \"$description\", but it did not appear within ${UI_TIMEOUT_MS}ms" }

    fun tapDescription(description: String) {
        assertShowsDescription(description).click()
    }

    /** Taps the back arrow of the top bar. */
    fun navigateUp() {
        tapDescription("Navigate up")
    }

    fun assertGone(text: String) {
        assertTrue(
            "Expected \"$text\" to disappear within ${UI_TIMEOUT_MS}ms",
            device.wait(Until.gone(By.text(text)), UI_TIMEOUT_MS),
        )
    }
}
