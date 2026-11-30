package de.ywegel.svenska.ui.reworkedquiz.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * The frame of every quiz card: [topBar] and [chips] on top, [actionBar] right above the keyboard. The keyboard stays
 * open during the whole quiz, so [content] gets whatever height is left in between.
 *
 * @param snackbarHost Shown right above the [actionBar], so it never covers the card or the next step.
 */
@Composable
fun QuizPageLayout(
    topBar: @Composable () -> Unit,
    chips: @Composable () -> Unit,
    actionBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        // The action bar is the bottom bar, as the Scaffold places the snackbar right above it
        bottomBar = {
            // safeDrawing includes the keyboard, so the action bar sits right above it
            Box(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
                actionBar()
            }
        },
        snackbarHost = snackbarHost,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            topBar()
            chips()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = Spacings.m, end = Spacings.m, top = Spacings.s),
            ) {
                content()
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 400)
@Composable
private fun QuizPageLayoutWithSnackbarPreview() {
    SvenskaTheme {
        QuizPageLayout(
            topBar = { QuizTopBar(answeredCount = 12, remainingCount = 26, onClose = {}, onEditWord = {}) },
            chips = {},
            actionBar = {
                QuizActionBar(
                    primary = PrimaryQuizAction.NEXT,
                    onPrimaryClick = {},
                    secondary = null,
                    onSecondaryClick = {},
                )
            },
            snackbarHost = { Snackbar(modifier = Modifier.padding(Spacings.s)) { Text("Counted as right") } },
        ) {
            PromptCard(framed = true, modifier = Modifier.fillMaxSize()) {
                Text("vägg", style = SvenskaTheme.typography.displayMedium)
            }
        }
    }
}
