package de.ywegel.svenska.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.ui.theme.Spacings

/** Scaffold content padding plus room for the FAB stack, so the FABs don't cover the last list item. */
@Composable
fun rememberContentPaddingAboveFabs(scaffoldPadding: PaddingValues, fabStackHeightPx: Int): PaddingValues {
    val fabStackHeight = with(LocalDensity.current) { fabStackHeightPx.toDp() }
    val extraBottom = ScaffoldFabMargin + fabStackHeight + Spacings.xs

    return remember(scaffoldPadding, extraBottom) { PaddingAboveFabs(scaffoldPadding, extraBottom) }
}

// Delegates instead of copying: Scaffold's padding values are state-backed and change later (e.g. insets).
private class PaddingAboveFabs(private val scaffoldPadding: PaddingValues, private val extraBottom: Dp) :
    PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        scaffoldPadding.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp = scaffoldPadding.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        scaffoldPadding.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp = scaffoldPadding.calculateBottomPadding() + extraBottom
}

// Material3 keeps the Scaffold's FAB margin internal, so it is copied here.
private val ScaffoldFabMargin = 16.dp
