package de.ywegel.svenska.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Calculates and remembers padding values for a Column inside a Scaffold.
 * Use this to ensure the Column respects top, start, and end insets while allowing
 * content to be drawn behind the navigation bar.
 * Add a [de.ywegel.svenska.ui.common.NavigationBarSpacer] at the end of the Column to handle bottom insets.
 */
@Composable
fun rememberColumnScaffoldInsets(paddingValues: PaddingValues, topPadding: Dp = 0.dp): PaddingValues {
    return remember(paddingValues, topPadding) { ColumnScaffoldInsets(paddingValues, topPadding) }
}

// Delegates instead of copying: Scaffold's padding values are state-backed and change later (e.g. the top bar height).
private class ColumnScaffoldInsets(private val scaffoldPadding: PaddingValues, private val topPadding: Dp) :
    PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        scaffoldPadding.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp = scaffoldPadding.calculateTopPadding() + topPadding

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        scaffoldPadding.calculateRightPadding(layoutDirection)

    // 0 to allow drawing behind the navbar. A spacer is added at the end of the Column
    override fun calculateBottomPadding(): Dp = 0.dp
}
