package de.ywegel.svenska.ui.reworkedquiz.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.layout.LargeButton
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizCard
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** Offers a way out after a round of cards, without making the user feel they have to stop. */
@Suppress("detekt:LongParameterList")
@Composable
fun SessionBreakScreen(
    rightCount: Int,
    toRepeatCount: Int,
    newCount: Int,
    stillOpenCount: Int,
    stillOpenMinutes: Int,
    onContinue: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    SessionOverviewLayout(
        topBar = topBar,
        actions = {
            LargeButton(
                text = stringResource(R.string.reworkedQuiz_break_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.reworkedQuiz_break_finish))
            }
        },
        modifier = modifier,
    ) {
        BreakHeadline(doneCount = rightCount + toRepeatCount)
        QuizCard(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacings.m)) {
                SessionStat(rightCount, stringResource(R.string.reworkedQuiz_stat_right), Modifier.weight(1f))
                SessionStat(toRepeatCount, stringResource(R.string.reworkedQuiz_stat_to_repeat), Modifier.weight(1f))
                SessionStat(newCount, stringResource(R.string.reworkedQuiz_stat_new), Modifier.weight(1f))
            }
            AnswerSplitBar(rightCount = rightCount, toRepeatCount = toRepeatCount)
        }
        StillOpenCard(count = stillOpenCount, minutes = stillOpenMinutes)
    }
}

@Composable
private fun BreakHeadline(doneCount: Int) {
    Column(
        modifier = Modifier.padding(horizontal = Spacings.xs),
        verticalArrangement = Arrangement.spacedBy(Spacings.xxs),
    ) {
        Text(
            text = pluralStringResource(R.plurals.reworkedQuiz_break_title, doneCount, doneCount),
            style = SvenskaTheme.typography.displaySmall,
        )
        Text(
            text = stringResource(R.string.reworkedQuiz_break_description),
            style = SvenskaTheme.typography.bodyLarge,
            color = SvenskaTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun StillOpenCard(count: Int, minutes: Int) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacings.m),
            horizontalArrangement = Arrangement.spacedBy(Spacings.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(count.toString(), style = SvenskaTheme.typography.displayMedium, color = SvenskaTheme.colors.primary)
            Column {
                Text(stringResource(R.string.reworkedQuiz_break_still_open), style = SvenskaTheme.typography.bodyLarge)
                Text(
                    text = stringResource(
                        R.string.reworkedQuiz_break_still_open_description,
                        pluralStringResource(R.plurals.reworkedQuiz_minutes, minutes, minutes),
                    ),
                    style = SvenskaTheme.typography.bodyMedium,
                    color = SvenskaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

// 568 dp is what a 360×640 phone leaves without status and navigation bar
@Preview(widthDp = 360, heightDp = 568)
@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 720, fontScale = 1.3f)
@Composable
private fun SessionBreakScreenPreview() {
    SvenskaTheme {
        SessionBreakScreen(
            topBar = { QuizTopBar(answeredCount = 25, remainingCount = 13, onClose = {}, onEditWord = null) },
            rightCount = 21,
            toRepeatCount = 4,
            newCount = 3,
            stillOpenCount = 13,
            stillOpenMinutes = 5,
            onContinue = {},
            onFinish = {},
        )
    }
}
