package de.ywegel.svenska.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.ui.theme.Spacings

/**
 * Content padding for a list inside a Scaffold, with enough room at the bottom that the
 * Scaffold's FABs don't cover the last item when scrolled to the end.
 * [fabStackHeightPx] is the measured height of the whole FAB stack, e.g. from `Modifier.onSizeChanged`.
 */
@Composable
fun rememberContentPaddingAboveFabs(scaffoldPadding: PaddingValues, fabStackHeightPx: Int): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current

    return remember(scaffoldPadding, fabStackHeightPx, layoutDirection, density) {
        val fabStackHeight = with(density) { fabStackHeightPx.toDp() }
        PaddingValues(
            start = scaffoldPadding.calculateStartPadding(layoutDirection),
            top = scaffoldPadding.calculateTopPadding(),
            end = scaffoldPadding.calculateEndPadding(layoutDirection),
            bottom = scaffoldPadding.calculateBottomPadding() + ScaffoldFabMargin + fabStackHeight + Spacings.xs,
        )
    }
}

// Material3 keeps the Scaffold's FAB margin internal, so it is copied here.
private val ScaffoldFabMargin = 16.dp
