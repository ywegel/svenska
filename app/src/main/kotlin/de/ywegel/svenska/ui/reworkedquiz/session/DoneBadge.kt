package de.ywegel.svenska.ui.reworkedquiz.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.ui.reworkedquiz.theme.ratingColors
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/** Marks that nothing is left for now, at the end of a session or when nothing is due. */
@Composable
fun DoneBadge(modifier: Modifier = Modifier) {
    val colors = ratingColors(FsrsRating.GOOD)
    Box(
        modifier = modifier
            .size(72.dp)
            .background(colors.container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(SvenskaIcons.Check, contentDescription = null, modifier = Modifier.size(36.dp), tint = colors.accent)
    }
}

@Preview
@Composable
private fun DoneBadgePreview() {
    SvenskaTheme {
        DoneBadge()
    }
}
