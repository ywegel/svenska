package de.ywegel.svenska.ui.reworkedquiz.run

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import de.ywegel.svenska.R
import de.ywegel.svenska.navigation.ReworkedQuizGraph
import de.ywegel.svenska.ui.common.TopAppTextBar

// TODO: Draw the session states here, once the ViewModel exists
@OptIn(ExperimentalMaterial3Api::class)
@Destination<ReworkedQuizGraph>
@Composable
fun QuizRunScreen(navigator: DestinationsNavigator) {
    Scaffold(
        topBar = {
            TopAppTextBar(
                title = stringResource(R.string.reworkedQuiz_start_title),
                onNavigateUp = { navigator.navigateUp() },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.reworkedQuiz_run_placeholder))
        }
    }
}
