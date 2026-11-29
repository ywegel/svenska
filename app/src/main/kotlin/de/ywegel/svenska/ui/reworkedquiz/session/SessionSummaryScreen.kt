package de.ywegel.svenska.ui.reworkedquiz.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.layout.LargeButton
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizCard
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** What the session achieved, and what comes tomorrow. */
@Suppress("detekt:LongParameterList")
@Composable
fun SessionSummaryScreen(
    rightCount: Int,
    repeatedCount: Int,
    newWordsCount: Int,
    newFormsCount: Int,
    minutes: Int,
    dueTomorrowCount: Int,
    newPerDay: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    SessionOverviewLayout(
        topBar = topBar,
        actions = {
            LargeButton(
                text = stringResource(R.string.reworkedQuiz_action_done),
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        modifier = modifier,
    ) {
        SummaryHeadline(cardCount = rightCount + repeatedCount, minutes = minutes)
        QuizCard(modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacings.m)) {
                SessionStat(rightCount, stringResource(R.string.reworkedQuiz_stat_right), Modifier.weight(1f))
                SessionStat(repeatedCount, stringResource(R.string.reworkedQuiz_stat_repeated), Modifier.weight(1f))
            }
            AnswerSplitBar(rightCount = rightCount, toRepeatCount = repeatedCount)
            HorizontalDivider(color = SvenskaTheme.colors.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacings.m)) {
                SessionStat(newWordsCount, stringResource(R.string.reworkedQuiz_stat_new_words), Modifier.weight(1f))
                SessionStat(newFormsCount, stringResource(R.string.reworkedQuiz_stat_new_forms), Modifier.weight(1f))
            }
        }
        TomorrowCard(dueCount = dueTomorrowCount, newPerDay = newPerDay)
    }
}

@Composable
private fun SummaryHeadline(cardCount: Int, minutes: Int) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Spacings.m),
        verticalArrangement = Arrangement.spacedBy(Spacings.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DoneBadge(modifier = Modifier.padding(bottom = Spacings.xs))
        Text(stringResource(R.string.reworkedQuiz_summary_title), style = SvenskaTheme.typography.displaySmall)
        Text(
            text = stringResource(
                R.string.reworkedQuiz_summary_description,
                pluralStringResource(R.plurals.reworkedQuiz_cards, cardCount, cardCount),
                pluralStringResource(R.plurals.reworkedQuiz_minutes, minutes, minutes),
            ),
            style = SvenskaTheme.typography.bodyLarge,
            color = SvenskaTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TomorrowCard(dueCount: Int, newPerDay: Int) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = {
                Text(pluralStringResource(R.plurals.reworkedQuiz_cards_tomorrow, dueCount, dueCount))
            },
            supportingContent = {
                Text(pluralStringResource(R.plurals.reworkedQuiz_summary_new_tomorrow, newPerDay, newPerDay))
            },
            leadingContent = { Icon(SvenskaIcons.CalendarMonth, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

// 568 dp is what a 360×640 phone leaves without status and navigation bar
@Preview(widthDp = 360, heightDp = 568)
@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 720, fontScale = 1.3f)
@Composable
private fun SessionSummaryScreenPreview() {
    SvenskaTheme {
        SessionSummaryScreen(
            topBar = { QuizTopBar(answeredCount = 38, remainingCount = 0, onClose = null, onEditWord = null) },
            rightCount = 31,
            repeatedCount = 7,
            newWordsCount = 8,
            newFormsCount = 2,
            minutes = 14,
            dueTomorrowCount = 18,
            newPerDay = 10,
            onDone = {},
        )
    }
}
