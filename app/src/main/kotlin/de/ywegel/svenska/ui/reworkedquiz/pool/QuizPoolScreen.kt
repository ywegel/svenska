package de.ywegel.svenska.ui.reworkedquiz.pool

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import de.ywegel.svenska.R
import de.ywegel.svenska.navigation.ReworkedQuizGraph
import de.ywegel.svenska.ui.common.TopAppTextBar
import de.ywegel.svenska.ui.theme.SvenskaTheme

// TODO: Show the words of the pool, filtered by the nav args at first
@Destination<ReworkedQuizGraph>(navArgs = QuizPoolScreenNavArgs::class)
@Composable
fun QuizPoolScreen(navigator: DestinationsNavigator) {
    QuizPoolScreen(onNavigateUp = { navigator.navigateUp() })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuizPoolScreen(onNavigateUp: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppTextBar(
                title = stringResource(R.string.reworkedQuiz_pool_title),
                onNavigateUp = onNavigateUp,
                navigationIcon = Icons.AutoMirrored.Outlined.ArrowBack,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding))
    }
}

@Preview
@Composable
private fun QuizPoolScreenPreview() {
    SvenskaTheme {
        QuizPoolScreen(onNavigateUp = {})
    }
}
