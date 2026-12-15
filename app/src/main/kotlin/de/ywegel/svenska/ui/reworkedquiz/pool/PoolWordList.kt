package de.ywegel.svenska.ui.reworkedquiz.pool

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.VocabularyPoolState
import de.ywegel.svenska.data.model.quiz.VocabularyWithPoolState
import de.ywegel.svenska.data.model.vocabulariesWithPoolState
import de.ywegel.svenska.ui.common.vocabulary.PoolToggleSwipeBox
import de.ywegel.svenska.ui.overview.VocabularyListItem
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber
import java.text.DateFormatSymbols

/** The pool words as the list shows them: grouped by day while sorted by queue time, else without headers. */
sealed interface PoolWords {
    val isEmpty: Boolean

    data class ByDay(val days: List<PoolDaySection>) : PoolWords {
        override val isEmpty: Boolean get() = days.all { it.words.isEmpty() }
    }

    data class Ungrouped(val words: List<VocabularyWithPoolState>) : PoolWords {
        override val isEmpty: Boolean get() = words.isEmpty()
    }
}

data class PoolDaySection(val day: PoolDay, val words: List<VocabularyWithPoolState>)

/** The day a word is expected in the quiz. Only an estimate, words that are already in the quiz have none. */
sealed interface PoolDay {
    data object AlreadyStarted : PoolDay
    data object Today : PoolDay
    data object Tomorrow : PoolDay
    data class Later(val dayOfWeek: DayOfWeek) : PoolDay
}

@Composable
fun PoolWordList(
    words: PoolWords,
    onWordClick: (Vocabulary) -> Unit,
    onTogglePool: (VocabularyWithPoolState) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = Spacings.m, end = Spacings.m, bottom = Spacings.xl),
        verticalArrangement = Arrangement.spacedBy(Spacings.xs),
    ) {
        when (words) {
            is PoolWords.ByDay -> for (section in words.days) {
                // Keys must fit into a Bundle. As Strings they can't clash with the Int ids of the words either.
                stickyHeader(key = section.day.toString()) { PoolDayHeader(section.day) }
                poolWordItems(section.words, onWordClick, onTogglePool)
            }

            is PoolWords.Ungrouped -> poolWordItems(words.words, onWordClick, onTogglePool)
        }
    }
}

private fun LazyListScope.poolWordItems(
    words: List<VocabularyWithPoolState>,
    onWordClick: (Vocabulary) -> Unit,
    onTogglePool: (VocabularyWithPoolState) -> Unit,
) {
    items(items = words, key = { it.vocabulary.id }) { word ->
        PoolToggleSwipeBox(
            poolState = word.poolState,
            onTogglePool = { onTogglePool(word) },
            modifier = Modifier.animateItem(),
        ) {
            VocabularyListItem(vocabulary = word.vocabulary, poolState = word.poolState, onClick = onWordClick)
        }
    }
}

@Composable
private fun PoolDayHeader(day: PoolDay) {
    // The surface keeps the rows from shining through while the header sticks on top.
    Surface(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(top = Spacings.s, bottom = Spacings.xxs),
            horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
        ) {
            Text(text = day.title(), style = SvenskaTheme.typography.titleSmall, color = SvenskaTheme.colors.primary)
            day.hint()?.let { hint ->
                Text(
                    text = hint,
                    style = SvenskaTheme.typography.bodyMedium,
                    color = SvenskaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PoolDay.title(): String = when (this) {
    PoolDay.AlreadyStarted -> stringResource(R.string.reworkedQuiz_pool_already_started)
    PoolDay.Today -> stringResource(R.string.reworkedQuiz_pool_today)
    PoolDay.Tomorrow -> stringResource(R.string.reworkedQuiz_pool_tomorrow)
    // java.time needs API 26, DateFormatSymbols counts the days from Sunday = 1.
    is PoolDay.Later -> DateFormatSymbols.getInstance().weekdays[dayOfWeek.isoDayNumber % DAYS_PER_WEEK + 1]
}

@Composable
private fun PoolDay.hint(): String? = when (this) {
    PoolDay.Today -> stringResource(R.string.reworkedQuiz_pool_today_hint)
    PoolDay.Tomorrow -> stringResource(R.string.reworkedQuiz_pool_tomorrow_hint)
    PoolDay.AlreadyStarted, is PoolDay.Later -> null
}

private const val DAYS_PER_WEEK = 7

internal fun previewPoolWordsByDay(): PoolWords.ByDay {
    val (started, waiting) = vocabulariesWithPoolState()
        .filter { it.poolState != VocabularyPoolState.NotInPool }
        .partition { it.poolState != VocabularyPoolState.Queued }
    return PoolWords.ByDay(
        listOf(PoolDaySection(PoolDay.AlreadyStarted, started), PoolDaySection(PoolDay.Today, waiting)),
    )
}

@Preview(showBackground = true)
@Composable
private fun PoolWordListByDayPreview() {
    SvenskaTheme {
        PoolWordList(words = previewPoolWordsByDay(), onWordClick = {}, onTogglePool = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun PoolWordListUngroupedPreview() {
    SvenskaTheme {
        PoolWordList(
            words = PoolWords.Ungrouped(previewPoolWordsByDay().days.flatMap { it.words }),
            onWordClick = {},
            onTogglePool = {},
        )
    }
}
