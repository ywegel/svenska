package de.ywegel.svenska.ui.reworkedquiz.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.ywegel.svenska.ui.theme.Spacings

/**
 * The frame of every quiz card: [topBar] and [chips] on top, [actionBar] right above the keyboard. The keyboard stays
 * open during the whole quiz, so [content] gets whatever height is left in between.
 */
@Composable
fun QuizPageLayout(
    topBar: @Composable () -> Unit,
    chips: @Composable () -> Unit,
    actionBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // safeDrawing includes the keyboard, so the action bar sits right above it
    Scaffold(modifier = modifier, contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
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
            actionBar()
        }
    }
}
