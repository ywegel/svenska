@file:Suppress("detekt:MagicNumber")

package de.ywegel.svenska.ui.reworkedquiz.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating
import kotlin.math.abs
import kotlin.math.min

// Material has no success or warning role, so these tones are shifted towards the primary hue like Material's
// harmonize, which keeps them fitting to the dynamic color scheme.
private val correctLight = RatingColors(Color(0xFFD8F0CF), Color(0xFF0F2A0A), Color(0xFF2E6B1F))
private val correctDark = RatingColors(Color(0xFF1F4A16), Color(0xFFD8F0CF), Color(0xFF9DD68A))
private val hardLight = RatingColors(Color(0xFFFFDCC1), Color(0xFF2E1500), Color(0xFF7A3E00))
private val hardDark = RatingColors(Color(0xFF5C2E00), Color(0xFFFFDCC1), Color(0xFFFFB77A))

private const val MAX_HUE_SHIFT = 15f
private const val HALF_CIRCLE = 180f
private const val FULL_CIRCLE = 360f

@ReadOnlyComposable
@Composable
fun ratingColors(rating: FsrsRating): RatingColors {
    val colors = SvenskaTheme.colors
    val isDark = colors.surface.luminance() < 0.5f
    return when (rating) {
        FsrsRating.AGAIN -> RatingColors(colors.errorContainer, colors.onErrorContainer, colors.error)
        FsrsRating.HARD -> (if (isDark) hardDark else hardLight).harmonizedWith(colors.primary)
        FsrsRating.GOOD, FsrsRating.EASY -> (if (isDark) correctDark else correctLight).harmonizedWith(colors.primary)
    }
}

@Immutable
data class RatingColors(val container: Color, val content: Color, val accent: Color)

/** The color of the part of a form that changes, e.g. "ar" in "bilar". It ties the forms to their word group. */
val groupEndingColor: Color
    @ReadOnlyComposable
    @Composable
    get() = SvenskaTheme.colors.tertiary

private fun RatingColors.harmonizedWith(source: Color) = RatingColors(
    container = container.harmonizedWith(source),
    content = content.harmonizedWith(source),
    accent = accent.harmonizedWith(source),
)

private fun Color.harmonizedWith(source: Color): Color {
    val hsl = FloatArray(3).also { ColorUtils.colorToHSL(toArgb(), it) }
    val sourceHue = FloatArray(3).also { ColorUtils.colorToHSL(source.toArgb(), it) }[0]
    val difference = ((sourceHue - hsl[0] + FULL_CIRCLE + HALF_CIRCLE) % FULL_CIRCLE) - HALF_CIRCLE
    val shift = min(abs(difference) * 0.5f, MAX_HUE_SHIFT) * if (difference < 0) -1 else 1
    hsl[0] = (hsl[0] + shift + FULL_CIRCLE) % FULL_CIRCLE
    return Color(ColorUtils.HSLToColor(hsl))
}
