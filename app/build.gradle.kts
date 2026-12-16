@file:OptIn(ExperimentalRoborazziApi::class)

import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import io.sentry.android.gradle.instrumentation.logcat.LogcatLevel
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.com.android.application)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.dagger.hilt.android)
    alias(libs.plugins.google.ksp)
    alias(libs.plugins.about.libraries.android)
    alias(libs.plugins.junit5)
    alias(libs.plugins.room)
    alias(libs.plugins.kotlinx.kover)
    alias(libs.plugins.sentry.io)
    alias(libs.plugins.roborazzi)
    id("kotlin-parcelize")
}

object LocalPropertiesManager {
    private fun getKey(project: Project, keyName: String): String? {
        try {
            val props = Properties().apply {
                project.rootProject.file("local.properties").inputStream().use {
                    load(it)
                }
            }
            return props.getProperty(keyName, null)
        } catch (e: Exception) {
            return null
        }
    }

    fun getSentryDsn(project: Project): String? {
        return getKey(project, "sentryDsn")
    }
}

// Resolved once at configuration time so the manifest placeholder (below) and the
// release guard (bottom of this file) agree on the same value.
val releaseSentryDsn: String? = LocalPropertiesManager
    .getSentryDsn(rootProject)?.takeIf { it.isNotBlank() } ?: System.getenv("SENTRY_DSN")

android {
    namespace = "de.ywegel.svenska"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "de.ywegel.svenska"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = libs.versions.app.version.code.get().toInt()
        versionName = libs.versions.app.version.name.get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // TODO: Remove once the new quiz is finished and its entry is shown to everyone
        buildConfigField("boolean", "SHOW_NEW_QUIZ_ENTRY", "false")
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "keystore.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["sentryDsn"] = ""
            buildConfigField("boolean", "SHOW_NEW_QUIZ_ENTRY", "true")
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Empty is a safe default here: this only feeds the manifest placeholder, evaluated for every
            // build type on every sync. A missing DSN is caught for real by the guard at the bottom of this
            // file, which only runs when a release artifact is actually assembled.
            manifestPlaceholders["sentryDsn"] = releaseSentryDsn ?: ""
        }
        create("beta") {
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beat"

            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("debug")
            manifestPlaceholders["sentryDsn"] = ""
        }
        create("smoke") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            manifestPlaceholders["sentryDsn"] = ""
            // The only code difference to release: lets the smoke test reach the unreleased new quiz
            buildConfigField("boolean", "SHOW_NEW_QUIZ_ENTRY", "true")
        }
    }
    sourceSets {
        getByName("androidTest").assets.directories += "$projectDir/schemas"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.java.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.java.get())
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    lint {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        checkAllWarnings = true
        warningsAsErrors = true
        checkDependencies = true
        checkGeneratedSources = true
        enable += listOf(
            "UnusedIds",
            "UnusedResources",
            "UnusedQuantity",
        )
        disable += listOf(
            "AndroidGradlePluginVersion",
            "ComposableLambdaParameterNaming",
            "DuplicateStrings",
            "GradleDependency",
            "NewerVersionAvailable",
        )
        checkGeneratedSources = false
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperties["robolectric.pixelCopyRenderMode"] = "hardware"
            }
        }
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.serialization)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.icons)
    implementation(libs.compose.activity)
    implementation(libs.compose.viewmodel)
    implementation(libs.compose.lifecycle.runtime)

    // Compose navigation
    implementation(libs.compose.navigation.destinations.core)
    ksp(libs.compose.navigation.destinations.ksp)

    // compose tests
    debugImplementation(libs.compose.ui.test.manifest)
    androidTestImplementation(libs.compose.ui.test.junit4)

    // Room
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.ktx)
    testImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.room.testing)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation)

    // Datastore
    implementation(libs.androidx.datastore)

    // About libraries
    implementation(libs.about.libraries.core)
    implementation(libs.about.libraries.compose.m3)

    // Splash screen
    implementation(libs.splish.splash.screen)

    // Fsrs
    implementation(libs.fsrs.kt)

    // testing
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    androidTestImplementation(libs.mockk.android)
    testImplementation(libs.assertk)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.strikt)
    androidTestImplementation(libs.strikt)
    testImplementation(libs.konsist)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.compose.scanner)
    testImplementation(libs.roborazzi.compose.scanner.sergio.dependency)
    testImplementation(libs.compose.ui.test.junit4)

    // junit5
    testImplementation(libs.junit5.api)
    androidTestImplementation(libs.junit5.api)
    testRuntimeOnly(libs.junit5.engine)
    testImplementation(libs.junit5.params)

    // Enable junit4 tests
    testImplementation(libs.junit)
    testRuntimeOnly(libs.junit.vintage.engine)
    androidTestImplementation(libs.androidx.test.ext.junit)

    testImplementation(libs.lifecycle.viewmodel.testing)

    // Hilt testing
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.get()))
    }
}

ksp {
    arg("room.generateKotlin", "true")
}

room {
    schemaDirectory("$projectDir/schemas")
}

hilt {
    enableAggregatingTask = true
}

kover {
    reports {
        filters {
            excludes {
                classes(
                    "_generated._ramcosta._composedestinations._moduleregistry.*",
                    "com.ramcosta.composedestinations.generated.*",
                    "dagger.hilt.internal.aggregatedroot.codegen.*",
                    "hilt_aggregated_deps.*",
                    "*_Factory*",
                    "*_Impl*",
                    "*_HiltModules*",
                )
                annotatedBy("androidx.compose.ui.tooling.preview.Preview*")
            }
        }
    }
}

sentry {
    org.set("ywegel")
    projectName.set("svenska")
    ignoredBuildTypes.set(listOf("debug", "smoke"))

    includeSourceContext = true
    includeNativeSources = true
    includeProguardMapping = true
    uploadNativeSymbols = true
    autoUploadProguardMapping = true
    autoUploadNativeSymbols = true
    autoUploadSourceContext = true

    tracingInstrumentation {
        logcat {
            enabled = true
            minLevel = LogcatLevel.INFO
        }
    }
}

// Fail loudly if a release artifact gets built without a Sentry DSN, e.g. because a CI secret was
// renamed or dropped. Hooked into manifest processing specifically (not assembleRelease/bundleRelease)
// so it fails before compilation/signing/packaging do any work, and never affects sync or the
// debug/beta variants.
tasks.matching { it.name == "processReleaseManifest" }.configureEach {
    doFirst {
        check(!releaseSentryDsn.isNullOrBlank()) {
            "SENTRY_DSN is missing for the release build. Set 'sentryDsn' in local.properties or the " +
                "SENTRY_DSN environment variable before building a release artifact."
        }
    }
}

roborazzi {
    generateComposePreviewRobolectricTests {
        enable = true
        packages = listOf("de.ywegel.svenska")
        includePrivatePreviews = true
        testerQualifiedClassName = "de.ywegel.svenska.screenshots.SvenskaComposePreviewTester"
        // The tester delegates scanning to AndroidComposePreviewTester, which honors includePrivatePreviews
        useScanOptionParametersInTester = true
        robolectricConfig = mapOf(
            "sdk" to "[32]",
            "qualifiers" to "RobolectricDeviceQualifiers.Pixel5",
        )
    }
}
