package de.ywegel.svenska.ui.reworkedquiz.layout

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Picks the layout for the height of the content area between top bar and keyboard, not for the screen size: with the
 * keyboard open, every phone is compact.
 *
 * @param compact The layout below the lowest tier.
 * @param tiers Ordered from the lowest to the highest needed height.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> AdaptiveContent(
    compact: T,
    tiers: List<HeightTier<T>>,
    modifier: Modifier = Modifier,
    content: @Composable (layout: T) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        // While the keyboard slides, judge by the height after the animation, so the layout switches once instead of
        // jumping between tiers on every frame
        val keyboardStillToCome =
            WindowInsets.imeAnimationTarget.getBottom(density) - WindowInsets.ime.getBottom(density)
        val settledHeight = maxHeight - with(density) { keyboardStillToCome.toDp() }
        val layout = tiers.lastOrNull { settledHeight >= it.neededHeight(density.fontScale) }?.layout ?: compact
        content(layout)
    }
}

/**
 * A layout that is used once the content area has the height it needs.
 *
 * @param fixedHeight The part of the needed height that stays the same with any font scale, like paddings and gaps.
 * @param textHeight The part taken by text at font scale 1, which grows with a larger font.
 */
data class HeightTier<T>(val layout: T, val fixedHeight: Dp, val textHeight: Dp) {
    // Scaling only the text keeps larger fonts from dropping a layout that still fits
    fun neededHeight(fontScale: Float): Dp = fixedHeight + textHeight * fontScale
}
