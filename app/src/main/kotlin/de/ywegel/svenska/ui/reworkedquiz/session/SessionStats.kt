package de.ywegel.svenska.ui.reworkedquiz.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.reworkedquiz.theme.ratingColors
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/** One number of the break or the end of a session, e.g. "21 right". */
@Composable
fun SessionStat(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value.toString(), style = SvenskaTheme.typography.headlineLarge)
        Text(label, style = SvenskaTheme.typography.bodyMedium, color = SvenskaTheme.colors.onSurfaceVariant)
    }
}

/** How the answers of a session split into right and to repeat, as one bar. */
@Composable
fun AnswerSplitBar(rightCount: Int, toRepeatCount: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.reworkedQuiz_answer_split, rightCount, toRepeatCount)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacings.xxxs),
    ) {
        SplitPart(rightCount, ratingColors(FsrsRating.GOOD).accent)
        SplitPart(toRepeatCount, ratingColors(FsrsRating.AGAIN).accent)
    }
}

@Composable
private fun RowScope.SplitPart(count: Int, color: Color) {
    // A weight must be positive, an empty part is just left out
    if (count > 0) Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(color))
}

@Preview
@Composable
private fun SessionStatsPreview() {
    SvenskaTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacings.m)) {
                SessionStat(value = 21, label = "right", modifier = Modifier.weight(1f))
                SessionStat(value = 4, label = "to repeat", modifier = Modifier.weight(1f))
            }
            AnswerSplitBar(rightCount = 21, toRepeatCount = 4)
        }
    }
}
