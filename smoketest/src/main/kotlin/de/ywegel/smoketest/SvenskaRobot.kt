package de.ywegel.smoketest

import android.content.Intent
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import java.io.File

const val APP_PACKAGE = "de.ywegel.svenska"

private const val LAUNCH_TIMEOUT_MS = 15_000L
private const val UI_TIMEOUT_MS = 5_000L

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
        context.startActivity(intent)
        device.wait(Until.hasObject(By.pkg(APP_PACKAGE).depth(0)), LAUNCH_TIMEOUT_MS)
    }

    fun launch() {
        val context = instrumentation.context
        val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(APP_PACKAGE)) {
            "$APP_PACKAGE is not installed"
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        device.wait(Until.hasObject(By.pkg(APP_PACKAGE).depth(0)), LAUNCH_TIMEOUT_MS)
    }

    fun assertShows(text: String): UiObject2 = checkNotNull(
        device.wait(Until.findObject(By.text(text)), UI_TIMEOUT_MS),
    ) { "Expected \"$text\" on screen, but it did not appear within ${UI_TIMEOUT_MS}ms" }

    fun tap(text: String) {
        assertShows(text).click()
    }

    /** Taps the back arrow of the top bar. */
    fun navigateUp() {
        checkNotNull(device.wait(Until.findObject(By.desc("Navigate up")), UI_TIMEOUT_MS)) {
            "Expected a \"Navigate up\" button on screen, but it did not appear within ${UI_TIMEOUT_MS}ms"
        }.click()
    }

    fun assertGone(text: String) {
        assertTrue(
            "Expected \"$text\" to disappear within ${UI_TIMEOUT_MS}ms",
            device.wait(Until.gone(By.text(text)), UI_TIMEOUT_MS),
        )
    }
}
