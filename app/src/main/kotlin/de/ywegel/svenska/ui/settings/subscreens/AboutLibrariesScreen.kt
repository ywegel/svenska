@file:OptIn(ExperimentalMaterial3Api::class)

package de.ywegel.svenska.ui.settings.subscreens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Developer
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import de.ywegel.svenska.R
import de.ywegel.svenska.navigation.SettingsNavGraph
import de.ywegel.svenska.ui.common.TopAppTextBar
import de.ywegel.svenska.ui.theme.SvenskaTheme

@Destination<SettingsNavGraph>
@Composable
fun AboutLibrariesScreen(navigator: DestinationsNavigator) {
    val libraries by produceLibraries(R.raw.aboutlibraries)

    AboutLibrariesScreen(
        libraries = libraries,
        onNavigateUp = navigator::navigateUp,
    )
}

@Composable
private fun AboutLibrariesScreen(libraries: Libs?, onNavigateUp: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        topBar = {
            TopAppTextBar(
                title = stringResource(R.string.settings_about_libraries_title),
                onNavigateUp = onNavigateUp,
                navigationIcon = Icons.AutoMirrored.Default.ArrowBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LibrariesContainer(
            libraries = libraries,
            contentPadding = innerPadding,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        )
    }
}

private val apacheLicense = License(
    name = "Apache License 2.0",
    url = "https://www.apache.org/licenses/LICENSE-2.0",
    spdxId = "Apache-2.0",
    hash = "apache-2.0",
)

private val mitLicense = License(
    name = "MIT License",
    url = "https://opensource.org/licenses/MIT",
    spdxId = "MIT",
    hash = "mit",
)

private val fakePreviewLibraries = Libs(
    libraries = listOf(
        Library(
            uniqueId = "com.example:core",
            artifactVersion = "1.2.3",
            name = "Example Core",
            description = "A core library with a short description.",
            website = "https://example.com/core",
            developers = listOf(Developer(name = "Jane Doe", organisationUrl = null)),
            organization = null,
            scm = null,
            licenses = setOf(apacheLicense),
        ),
        Library(
            uniqueId = "com.example:ui",
            artifactVersion = "4.5.6",
            name = "Example UI",
            description = null,
            website = null,
            developers = emptyList(),
            organization = null,
            scm = null,
            licenses = setOf(apacheLicense),
        ),
        Library(
            uniqueId = "org.sample:parser",
            artifactVersion = "0.9.0",
            name = "Sample Parser",
            description = "Parses things.",
            website = "https://sample.org",
            developers = listOf(Developer(name = "John Roe", organisationUrl = null)),
            organization = null,
            scm = null,
            licenses = setOf(mitLicense),
        ),
    ),
    licenses = setOf(apacheLicense, mitLicense),
)

@Preview
@Composable
private fun AboutLibrariesScreenPreview() {
    SvenskaTheme {
        AboutLibrariesScreen(
            libraries = fakePreviewLibraries,
            onNavigateUp = {},
        )
    }
}
