import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.jlleitschuh.gradle.ktlint.reporter.ReporterType

plugins {
    alias(libs.plugins.com.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.dagger.hilt.android) apply false
    alias(libs.plugins.google.ksp) apply false
    alias(libs.plugins.about.libraries.android) apply false
    alias(libs.plugins.junit5) apply false
    alias(libs.plugins.kotlinx.serialization) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.android.library) apply false
}

// Lint setup shared by every module, so new modules get ktlint and detekt without extra configuration.
val ktlintPlugin = libs.plugins.ktlint.get()
val detektPlugin = libs.plugins.detekt.get()

// ktlint also runs on the root project, to check the root build scripts.
allprojects {
    apply(plugin = ktlintPlugin.pluginId)

    configure<KtlintExtension> {
        android.set(true)
        ignoreFailures.set(false)
        version.set("1.0.1")
        reporters {
            reporter(ReporterType.CHECKSTYLE)
            reporter(ReporterType.PLAIN)
            reporter(ReporterType.HTML)
        }
    }
}

// The root project has no sources, so detekt only runs in the modules.
subprojects {
    apply(plugin = detektPlugin.pluginId)

    configure<DetektExtension> {
        toolVersion = detektPlugin.version.requiredVersion
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        // One baseline per module; detekt ignores it while the file does not exist.
        baseline = rootProject.file("config/detekt/detekt-baseline-${project.name}.xml")
        buildUponDefaultConfig = true
    }

    tasks.withType<Detekt>().configureEach {
        reports {
            xml.required.set(true)
            md.required.set(true)
        }
    }
}
