package de.ywegel.svenska.ui.reworkedquiz.pool

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.QuizPoolStatus
import de.ywegel.svenska.data.model.quiz.VocabularyWithPoolState
import de.ywegel.svenska.navigation.ReworkedQuizGraph
import de.ywegel.svenska.ui.common.TopAppTextBar
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

// TODO: Load the pool in a ViewModel, starting with the filter from the nav args
@Destination<ReworkedQuizGraph>(navArgs = QuizPoolScreenNavArgs::class)
@Composable
fun QuizPoolScreen(navigator: DestinationsNavigator) {
    QuizPoolScreen(
        words = PoolWords.ByDay(emptyList()),
        filter = PoolFilter(),
        formsNeedReviewCount = 0,
        sort = PoolSort(),
        onNavigateUp = { navigator.navigateUp() },
        onToggleStatus = {},
        onToggleCheckForms = {},
        onClearFilter = {},
        onSortKeyClick = {},
        onWordClick = {},
        onTogglePool = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("detekt:LongParameterList")
@Composable
private fun QuizPoolScreen(
    words: PoolWords,
    filter: PoolFilter,
    formsNeedReviewCount: Int,
    sort: PoolSort,
    onNavigateUp: () -> Unit,
    onToggleStatus: (QuizPoolStatus) -> Unit,
    onToggleCheckForms: () -> Unit,
    onClearFilter: () -> Unit,
    onSortKeyClick: (PoolSortKey) -> Unit,
    onWordClick: (Vocabulary) -> Unit,
    onTogglePool: (VocabularyWithPoolState) -> Unit,
) {
    var showSortSheet by rememberSaveable { mutableStateOf(false) }

    if (showSortSheet) {
        PoolSortSheet(sort = sort, onSortKeyClick = onSortKeyClick, onDismiss = { showSortSheet = false })
    }

    Scaffold(
        topBar = {
            TopAppTextBar(
                title = stringResource(R.string.reworkedQuiz_pool_title),
                onNavigateUp = onNavigateUp,
                navigationIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                actions = {
                    IconButton(onClick = { showSortSheet = true }) {
                        Icon(
                            Icons.Rounded.SwapVert,
                            contentDescription = stringResource(R.string.reworkedQuiz_pool_sort),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PoolFilterChips(
                filter = filter,
                formsNeedReviewCount = formsNeedReviewCount,
                onToggleStatus = onToggleStatus,
                onToggleCheckForms = onToggleCheckForms,
            )
            if (words.isEmpty) {
                NoMatchingWords(
                    filter = filter,
                    onClearFilter = onClearFilter,
                    modifier = Modifier.weight(1f),
                )
            } else {
                PoolWordList(
                    words = words,
                    onWordClick = onWordClick,
                    onTogglePool = onTogglePool,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NoMatchingWords(filter: PoolFilter, onClearFilter: () -> Unit, modifier: Modifier = Modifier) {
    val texts = filter.emptyTexts()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacings.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacings.xs, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = SvenskaTheme.colors.primary,
            modifier = Modifier.size(EMPTY_ICON_SIZE),
        )
        Text(stringResource(texts.title), style = SvenskaTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = stringResource(texts.description),
            style = SvenskaTheme.typography.bodyMedium,
            color = SvenskaTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (filter.isActive) {
            FilledTonalButton(onClick = onClearFilter, modifier = Modifier.padding(top = Spacings.xs)) {
                Text(stringResource(R.string.reworkedQuiz_pool_show_all))
            }
        }
    }
}

private data class EmptyTexts(@StringRes val title: Int, @StringRes val description: Int)

/** Names the one selected status, as "no waiting words" tells more than "no words". */
private fun PoolFilter.emptyTexts(): EmptyTexts {
    val status = statuses.singleOrNull()
    return if (checkForms) {
        EmptyTexts(
            title = R.string.reworkedQuiz_pool_empty_forms_title,
            description = when (status) {
                null -> R.string.reworkedQuiz_pool_empty_forms
                QuizPoolStatus.QUEUED -> R.string.reworkedQuiz_pool_empty_forms_waiting
                QuizPoolStatus.ACTIVE -> R.string.reworkedQuiz_pool_empty_forms_active
                QuizPoolStatus.PAUSED -> R.string.reworkedQuiz_pool_empty_forms_paused
            },
        )
    } else {
        EmptyTexts(
            title = when (status) {
                null -> R.string.reworkedQuiz_pool_empty_title
                QuizPoolStatus.QUEUED -> R.string.reworkedQuiz_pool_empty_title_waiting
                QuizPoolStatus.ACTIVE -> R.string.reworkedQuiz_pool_empty_title_active
                QuizPoolStatus.PAUSED -> R.string.reworkedQuiz_pool_empty_title_paused
            },
            description = R.string.reworkedQuiz_pool_empty,
        )
    }
}

private val EMPTY_ICON_SIZE = 48.dp

@Preview
@Composable
private fun QuizPoolScreenPreview() {
    SvenskaTheme {
        QuizPoolScreenPreviewContent(words = previewPoolWordsByDay(), filter = PoolFilter(), sort = PoolSort())
    }
}

@Preview
@Composable
private fun QuizPoolScreenByStatusPreview() {
    SvenskaTheme {
        QuizPoolScreenPreviewContent(
            words = PoolWords.Ungrouped(previewPoolWordsByDay().days.flatMap { it.words }),
            filter = PoolFilter(statuses = setOf(QuizPoolStatus.ACTIVE, QuizPoolStatus.PAUSED)),
            sort = PoolSort(key = PoolSortKey.STATUS),
        )
    }
}

@Preview
@Composable
private fun QuizPoolScreenAllFormsCheckedPreview() {
    SvenskaTheme {
        QuizPoolScreenPreviewContent(
            words = PoolWords.ByDay(emptyList()),
            filter = PoolFilter(checkForms = true),
            sort = PoolSort(),
            formsNeedReviewCount = 0,
        )
    }
}

@Composable
private fun QuizPoolScreenPreviewContent(
    words: PoolWords,
    filter: PoolFilter,
    sort: PoolSort,
    formsNeedReviewCount: Int = 1,
) {
    QuizPoolScreen(
        words = words,
        filter = filter,
        formsNeedReviewCount = formsNeedReviewCount,
        sort = sort,
        onNavigateUp = {},
        onToggleStatus = {},
        onToggleCheckForms = {},
        onClearFilter = {},
        onSortKeyClick = {},
        onWordClick = {},
        onTogglePool = {},
    )
}
