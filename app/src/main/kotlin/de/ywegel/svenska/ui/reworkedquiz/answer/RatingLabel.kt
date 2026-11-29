package de.ywegel.svenska.ui.reworkedquiz.answer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.reworkedquiz.theme.ratingColors
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/** The rating an answer got, e.g. "✓ Good · typo". */
@Composable
fun RatingLabel(rating: FsrsRating, note: RatingNote?, modifier: Modifier = Modifier) {
    val ratingText = stringResource(rating.label)
    val noteText = note?.let { stringResource(it.label) }
    val text = noteText?.let { stringResource(R.string.reworkedQuiz_rating_with_note, ratingText, it) } ?: ratingText
    val color = ratingColors(rating).accent

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacings.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(rating.icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = color)
        Text(text, style = SvenskaTheme.typography.labelLarge, color = color, maxLines = 1)
    }
}

/** Why a rating is what it is, when that is not obvious from the answer alone. */
enum class RatingNote { TYPO, OVERRIDDEN }

private val FsrsRating.label: Int
    get() = when (this) {
        FsrsRating.AGAIN -> R.string.reworkedQuiz_rating_again
        FsrsRating.HARD -> R.string.reworkedQuiz_rating_hard
        FsrsRating.GOOD -> R.string.reworkedQuiz_rating_good
        FsrsRating.EASY -> R.string.reworkedQuiz_rating_easy
    }

private val FsrsRating.icon
    get() = when (this) {
        FsrsRating.AGAIN -> SvenskaIcons.Close
        // Two lines, the closest Material icon to "≈"
        FsrsRating.HARD -> SvenskaIcons.DragHandle
        FsrsRating.GOOD, FsrsRating.EASY -> SvenskaIcons.Check
    }

private val RatingNote.label: Int
    get() = when (this) {
        RatingNote.TYPO -> R.string.reworkedQuiz_rating_note_typo
        RatingNote.OVERRIDDEN -> R.string.reworkedQuiz_rating_note_overridden
    }

@Preview
@Composable
private fun RatingLabelPreview() {
    SvenskaTheme {
        RatingLabel(FsrsRating.GOOD, RatingNote.TYPO)
    }
}
