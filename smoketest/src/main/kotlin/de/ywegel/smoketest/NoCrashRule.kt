package de.ywegel.smoketest

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Assert.fail
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Fails the test if the app crashed or hit an ANR while it ran, even when every assertion passed,
 * e.g. because the crash happened on a background thread after the last check.
 */
class NoCrashRule : TestRule {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            device.executeShellCommand("logcat -b crash -b system -c")
            try {
                base.evaluate()
            } catch (stepFailure: Throwable) {
                crashReport()?.let { throw AssertionError(it, stepFailure) }
                throw stepFailure
            }
            crashReport()?.let(::fail)
        }
    }

    private fun crashReport(): String? {
        val crashes = device.executeShellCommand("logcat -d -b crash")
            .lineSequence()
            .filter { APP_PACKAGE in it }
            .toList()
        val anrs = device.executeShellCommand("logcat -d -b system")
            .lineSequence()
            .filter { "ANR in $APP_PACKAGE" in it }
            .toList()

        if (crashes.isEmpty() && anrs.isEmpty()) return null
        return "The app crashed or stopped responding:\n" +
            (crashes + anrs).joinToString("\n") +
            "\n\nFull crash log:\n" + device.executeShellCommand("logcat -d -b crash")
    }
}
