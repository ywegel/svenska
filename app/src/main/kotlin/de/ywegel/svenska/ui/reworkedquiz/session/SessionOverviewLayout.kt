package de.ywegel.svenska.ui.reworkedquiz.session

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * The frame of the screens between the cards, like the break and the end of a session: [topBar] on top, [actions]
 * pinned to the bottom, so the way on is always in reach. If [content] doesn't fit, e.g. on small phones with a large
 * font scale, it scrolls in between. Top bar and actions are tinted while content lies under them, which shows that
 * there is more to scroll to.
 */
@Composable
fun SessionOverviewLayout(
    topBar: @Composable () -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollState = rememberScrollState()

    // The bars handle the insets themselves, so their tint reaches behind the status and navigation bar
    Scaffold(modifier = modifier, contentWindowInsets = WindowInsets(0)) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ScrollTintedBar(
                tinted = scrollState.canScrollBackward,
                edge = InnerEdge.BOTTOM,
                insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ) {
                topBar()
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .verticalScroll(scrollState)
                    .padding(horizontal = Spacings.m, vertical = Spacings.xl),
                verticalArrangement = Arrangement.spacedBy(Spacings.xl),
                content = content,
            )
            ScrollTintedBar(
                tinted = scrollState.canScrollForward,
                edge = InnerEdge.TOP,
                insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacings.m, end = Spacings.m, top = Spacings.m, bottom = Spacings.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacings.xs),
                    content = actions,
                )
            }
        }
    }
}

private enum class InnerEdge { TOP, BOTTOM }

/**
 * Takes the color of a scrolled top app bar while [tinted], like the top bars of the other screens. A line at the
 * [edge] towards the content keeps cards apart that have the same color as the tint.
 */
@Composable
private fun ScrollTintedBar(
    tinted: Boolean,
    edge: InnerEdge,
    insets: WindowInsets,
    content: @Composable () -> Unit,
) {
    val color by animateColorAsState(
        targetValue = if (tinted) SvenskaTheme.colors.surfaceContainer else Color.Transparent,
        label = "scroll tint",
    )
    val lineColor by animateColorAsState(
        targetValue = if (tinted) SvenskaTheme.colors.outlineVariant else Color.Transparent,
        label = "scroll edge",
    )
    Column(modifier = Modifier.fillMaxWidth().background(color)) {
        if (edge == InnerEdge.TOP) HorizontalDivider(color = lineColor)
        Box(modifier = Modifier.windowInsetsPadding(insets)) { content() }
        if (edge == InnerEdge.BOTTOM) HorizontalDivider(color = lineColor)
    }
}
