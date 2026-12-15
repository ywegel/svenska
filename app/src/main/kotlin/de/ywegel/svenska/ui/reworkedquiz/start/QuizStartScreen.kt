package de.ywegel.svenska.ui.reworkedquiz.start

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.generated.destinations.ContainerScreenDestination
import com.ramcosta.composedestinations.generated.destinations.QuizPoolScreenDestination
import com.ramcosta.composedestinations.generated.destinations.QuizRunScreenDestination
import com.ramcosta.composedestinations.generated.destinations.WordGroupQuizScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.quiz.PoolCounts
import de.ywegel.svenska.domain.quiz.session.BACKLOG_LIMIT
import de.ywegel.svenska.domain.quiz.session.NEW_PER_DAY
import de.ywegel.svenska.domain.quiz.session.QuizSessionPreview
import de.ywegel.svenska.navigation.ReworkedQuizGraph
import de.ywegel.svenska.ui.common.IconButton
import de.ywegel.svenska.ui.common.TopAppTextBar
import de.ywegel.svenska.ui.reworkedquiz.header.QuizLabel
import de.ywegel.svenska.ui.reworkedquiz.layout.LargeButton
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizCard
import de.ywegel.svenska.ui.reworkedquiz.session.DoneBadge
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

private const val PARTS_SEPARATOR = " · "

sealed interface QuizStartState {
    data object Loading : QuizStartState

    data class Loaded(val preview: QuizSessionPreview) : QuizStartState
}

@Destination<ReworkedQuizGraph>(start = true)
@Composable
fun QuizStartScreen(navigator: DestinationsNavigator) {
    val viewModel: QuizStartViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Also after returning from a session, so the numbers show what is left
    LifecycleStartEffect(viewModel) {
        viewModel.refresh()
        onStopOrDispose {}
    }

    QuizStartScreen(
        state = state,
        // TODO: Make the limits a setting, until then the sheet only shows them
        limits = NewCardLimits(newPerDay = NEW_PER_DAY, backlogLimit = BACKLOG_LIMIT),
        onLimitsChange = {},
        onNavigateUp = { navigator.navigateUp() },
        onStart = { navigator.navigate(QuizRunScreenDestination) },
        onOpenPool = { navigator.navigate(QuizPoolScreenDestination(checkForms = false)) },
        onCheckForms = { navigator.navigate(QuizPoolScreenDestination(checkForms = true)) },
        onOpenWordLists = { navigator.popBackStack(ContainerScreenDestination, inclusive = false) },
        onFreePractice = { navigator.navigate(WordGroupQuizScreenDestination(containerId = null)) },
    )
}

@Suppress("detekt:LongParameterList")
@Composable
fun QuizStartScreen(
    state: QuizStartState,
    limits: NewCardLimits,
    onLimitsChange: (NewCardLimits) -> Unit,
    onNavigateUp: () -> Unit,
    onStart: () -> Unit,
    onOpenPool: () -> Unit,
    onCheckForms: () -> Unit,
    onOpenWordLists: () -> Unit,
    onFreePractice: () -> Unit,
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val onOpenSettings = { showSettings = true }

    if (showSettings) {
        QuizSettingsSheet(limits = limits, onLimitsChange = onLimitsChange, onDismiss = { showSettings = false })
    }

    when (state) {
        QuizStartState.Loading -> QuizStartScaffold(onNavigateUp = onNavigateUp, onOpenSettings = onOpenSettings) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is QuizStartState.Loaded -> QuizStartLayout(
            onNavigateUp = onNavigateUp,
            onOpenSettings = onOpenSettings,
            onFreePractice = onFreePractice,
        ) {
            when (val preview = state.preview) {
                is QuizSessionPreview.Ready -> {
                    TodayCard(
                        dueCount = preview.dueCount,
                        newWordsCount = preview.newWordsCount,
                        newFormsCount = preview.newFormsCount,
                        estimatedMinutes = preview.estimatedMinutes,
                        onStart = onStart,
                    )
                    PoolCard(pool = preview.pool, onOpenPool = onOpenPool, onCheckForms = onCheckForms) {
                        BacklogRow(backlogCount = preview.backlogCount, limits = limits)
                    }
                    DueForecast(dueCounts = preview.dueForecast)
                }

                is QuizSessionPreview.NothingDue -> {
                    NothingDueCard(nextDueIn = preview.nextDueIn, dueTomorrowCount = preview.dueTomorrowCount)
                    PoolCard(pool = preview.pool, onOpenPool = onOpenPool, onCheckForms = onCheckForms)
                    if (preview.pool.queued == 0) NoWordsWaitingHint(onOpenWordLists = onOpenWordLists)
                }
            }
        }
    }
}

/**
 * Everything scrolls together if it doesn't fit, as the start button sits on top anyway. When there is room, the way
 * to free practice stays at the bottom.
 */
@Composable
private fun QuizStartLayout(
    onNavigateUp: () -> Unit,
    onOpenSettings: () -> Unit,
    onFreePractice: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    QuizStartScaffold(onNavigateUp = onNavigateUp, onOpenSettings = onOpenSettings) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    // Fills the screen when the content is short, so free practice stays at the bottom
                    .heightIn(min = maxHeight)
                    .padding(start = Spacings.m, end = Spacings.m, top = Spacings.xs, bottom = Spacings.xl),
                // A weight would not work in a scrolling column, the arrangement pushes free practice down instead
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacings.m),
                    content = content,
                )
                FreePracticeEntry(onFreePractice = onFreePractice, modifier = Modifier.padding(top = Spacings.m))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuizStartScaffold(onNavigateUp: () -> Unit, onOpenSettings: () -> Unit, content: @Composable () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppTextBar(
                title = stringResource(R.string.reworkedQuiz_start_title),
                onNavigateUp = onNavigateUp,
                scrollBehavior = scrollBehavior,
                navigationIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                actions = {
                    IconButton(SvenskaIcons.Tune, stringResource(R.string.reworkedQuiz_settings_title)) {
                        onOpenSettings()
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            content()
        }
    }
}

@Composable
private fun TodayCard(
    dueCount: Int,
    newWordsCount: Int,
    newFormsCount: Int,
    estimatedMinutes: Int,
    onStart: () -> Unit,
) {
    val unitStyle = SpanStyle(fontSize = SvenskaTheme.typography.headlineSmall.fontSize)
    val details = listOfNotNull(
        stringResource(
            R.string.reworkedQuiz_start_estimate,
            pluralStringResource(R.plurals.reworkedQuiz_minutes, estimatedMinutes, estimatedMinutes),
        ),
        newWordsCount.takeIf { it > 0 }?.let {
            pluralStringResource(R.plurals.reworkedQuiz_start_new_words, it, it)
        },
        newFormsCount.takeIf { it > 0 }?.let {
            pluralStringResource(R.plurals.reworkedQuiz_start_new_forms, it, it)
        },
    ).joinToString(PARTS_SEPARATOR)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SvenskaTheme.shapes.extraLarge,
        color = SvenskaTheme.colors.primaryContainer,
    ) {
        Column(modifier = Modifier.padding(Spacings.xl), verticalArrangement = Arrangement.spacedBy(Spacings.xxs)) {
            Text(stringResource(R.string.reworkedQuiz_start_today), style = SvenskaTheme.typography.labelLarge)
            Text(
                text = buildAnnotatedString {
                    append("$dueCount ")
                    withStyle(unitStyle) { append(stringResource(R.string.reworkedQuiz_start_due)) }
                },
                style = SvenskaTheme.typography.displayLarge,
            )
            Text(details, style = SvenskaTheme.typography.bodyMedium)
            LargeButton(
                text = stringResource(R.string.reworkedQuiz_start_action),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().padding(top = Spacings.l),
            )
        }
    }
}

/** The way into the pool, and to the words in it whose forms need review. */
@Composable
private fun PoolCard(
    pool: PoolCounts,
    onOpenPool: () -> Unit,
    onCheckForms: () -> Unit,
    additionalRow: @Composable () -> Unit = {},
) {
    // The card rounds the outer corners, the rows only those towards their neighbors
    Column(
        modifier = Modifier.fillMaxWidth().clip(SvenskaTheme.shapes.extraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacings.xxxs),
    ) {
        PoolCardRow(
            icon = SvenskaIcons.Layers,
            headline = stringResource(R.string.reworkedQuiz_pool_title),
            supporting = listOf(
                pluralStringResource(R.plurals.reworkedQuiz_start_pool_waiting, pool.queued, pool.queued),
                pluralStringResource(R.plurals.reworkedQuiz_start_pool_active, pool.active, pool.active),
            ).joinToString(PARTS_SEPARATOR),
            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenPool),
            trailingContent = { OpenIcon() },
        )
        if (pool.formsNeedReview > 0) {
            PoolCardRow(
                icon = SvenskaIcons.WarningAmber,
                headline = stringResource(R.string.reworkedQuiz_start_check_forms),
                supporting = pluralStringResource(
                    R.plurals.reworkedQuiz_start_check_forms_count,
                    pool.formsNeedReview,
                    pool.formsNeedReview,
                ),
                modifier = Modifier.clickable(role = Role.Button, onClick = onCheckForms),
                colors = ListItemDefaults.colors(
                    containerColor = SvenskaTheme.colors.errorContainer,
                    headlineColor = SvenskaTheme.colors.onErrorContainer,
                    supportingColor = SvenskaTheme.colors.onErrorContainer,
                    leadingIconColor = SvenskaTheme.colors.error,
                    trailingIconColor = SvenskaTheme.colors.onErrorContainer,
                ),
                trailingContent = { OpenIcon() },
            )
        }
        additionalRow()
    }
}

/** Whether the backlog holds new words back. */
@Composable
private fun BacklogRow(backlogCount: Int, limits: NewCardLimits) {
    PoolCardRow(
        icon = SvenskaIcons.Schedule,
        headline = stringResource(R.string.reworkedQuiz_start_backlog, backlogCount, limits.backlogLimit),
        supporting = if (backlogCount > limits.backlogLimit) {
            stringResource(R.string.reworkedQuiz_start_backlog_full)
        } else {
            pluralStringResource(R.plurals.reworkedQuiz_start_backlog_open, limits.newPerDay, limits.newPerDay)
        },
    )
}

@Composable
private fun PoolCardRow(
    icon: ImageVector,
    headline: String,
    supporting: String,
    modifier: Modifier = Modifier,
    colors: ListItemColors = ListItemDefaults.colors(containerColor = SvenskaTheme.colors.surfaceContainer),
    trailingContent: @Composable (() -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(headline) },
        modifier = Modifier.clip(SvenskaTheme.shapes.extraSmall).then(modifier),
        supportingContent = { Text(supporting) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = trailingContent,
        colors = colors,
    )
}

@Composable
private fun OpenIcon() {
    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
}

@Composable
private fun DueForecast(dueCounts: List<Int>) {
    val highest = dueCounts.maxOrNull()?.coerceAtLeast(1) ?: return
    val lastDay = dueCounts.lastIndex
    val description = stringResource(R.string.reworkedQuiz_start_forecast_description, dueCounts.joinToString())

    Column(
        modifier = Modifier.padding(horizontal = Spacings.xs),
        verticalArrangement = Arrangement.spacedBy(Spacings.xs),
    ) {
        Text(
            text = pluralStringResource(R.plurals.reworkedQuiz_start_forecast, dueCounts.size, dueCounts.size),
            style = SvenskaTheme.typography.labelLarge,
            color = SvenskaTheme.colors.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clearAndSetSemantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
            verticalAlignment = Alignment.Bottom,
        ) {
            dueCounts.forEachIndexed { day, count ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(count.toFloat() / highest)
                        // An empty day still shows where its bar would be
                        .heightIn(min = 2.dp)
                        .background(
                            color = if (day == 0) SvenskaTheme.colors.primary else SvenskaTheme.colors.primaryContainer,
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            ForecastDayLabel(stringResource(R.string.reworkedQuiz_start_today))
            Spacer(Modifier.weight(1f))
            ForecastDayLabel(pluralStringResource(R.plurals.reworkedQuiz_start_forecast_last_day, lastDay, lastDay))
        }
    }
}

@Composable
private fun ForecastDayLabel(text: String) {
    Text(text, style = SvenskaTheme.typography.bodySmall, color = SvenskaTheme.colors.onSurfaceVariant)
}

@Composable
private fun NothingDueCard(nextDueIn: Duration?, dueTomorrowCount: Int) {
    QuizCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacings.xl, vertical = Spacings.xxl),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacings.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DoneBadge(modifier = Modifier.padding(bottom = Spacings.xs))
            Text(
                text = stringResource(R.string.reworkedQuiz_start_nothing_due),
                style = SvenskaTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            nextDueIn?.let {
                Text(
                    text = stringResource(R.string.reworkedQuiz_start_next_due, it.relativeToNow()),
                    style = SvenskaTheme.typography.bodyMedium,
                    color = SvenskaTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (dueTomorrowCount > 0) {
                QuizLabel(
                    borderColor = SvenskaTheme.colors.outlineVariant,
                    modifier = Modifier.padding(top = Spacings.xs),
                ) {
                    Text(
                        pluralStringResource(R.plurals.reworkedQuiz_cards_tomorrow, dueTomorrowCount, dueTomorrowCount),
                    )
                }
            }
        }
    }
}

// Relative to a fixed start, so the text only depends on the duration and not on the clock
private fun Duration.relativeToNow(): String =
    DateUtils.getRelativeTimeSpanString(inWholeMilliseconds, 0L, DateUtils.MINUTE_IN_MILLIS).toString()

@Composable
private fun NoWordsWaitingHint(onOpenWordLists: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacings.m), verticalArrangement = Arrangement.spacedBy(Spacings.xs)) {
            Text(stringResource(R.string.reworkedQuiz_start_pool_empty), style = SvenskaTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.reworkedQuiz_start_pool_empty_description),
                style = SvenskaTheme.typography.bodyMedium,
                color = SvenskaTheme.colors.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onOpenWordLists, modifier = Modifier.padding(top = Spacings.xs)) {
                Text(stringResource(R.string.reworkedQuiz_start_open_word_lists))
            }
        }
    }
}

/** Practice without touching the schedule, for when the user wants more than what is due. */
@Composable
private fun FreePracticeEntry(onFreePractice: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacings.xxs)) {
        OutlinedButton(onClick = onFreePractice, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(
                imageVector = SvenskaIcons.PlayArrow,
                contentDescription = null,
                modifier = Modifier.padding(end = Spacings.xs).size(18.dp),
            )
            Text(stringResource(R.string.reworkedQuiz_free_practice))
        }
        Text(
            text = stringResource(R.string.reworkedQuiz_free_practice_description),
            modifier = Modifier.fillMaxWidth(),
            style = SvenskaTheme.typography.bodySmall,
            color = SvenskaTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Suppress("detekt:MagicNumber")
// 568 dp is what a 360×640 phone leaves without status and navigation bar
@Preview(widthDp = 360, heightDp = 568)
@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 720, fontScale = 1.3f)
@Composable
private fun QuizStartReadyPreview() {
    SvenskaTheme {
        QuizStartScreen(
            state = QuizStartState.Loaded(
                QuizSessionPreview.Ready(
                    dueCount = 34,
                    newWordsCount = 8,
                    newFormsCount = 2,
                    estimatedMinutes = 12,
                    backlogCount = 41,
                    pool = PoolCounts(queued = 23, active = 140, formsNeedReview = 4),
                    dueForecast = listOf(34, 18, 22, 9, 14, 6, 11),
                ),
            ),
            limits = NewCardLimits(newPerDay = 10, backlogLimit = 100),
            onLimitsChange = {},
            onNavigateUp = {},
            onStart = {},
            onOpenPool = {},
            onCheckForms = {},
            onOpenWordLists = {},
            onFreePractice = {},
        )
    }
}

// 568 dp is what a 360×640 phone leaves without status and navigation bar
@Preview(widthDp = 360, heightDp = 568)
@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 720, fontScale = 1.3f)
@Composable
private fun QuizStartNothingDuePreview() {
    SvenskaTheme {
        QuizStartScreen(
            state = QuizStartState.Loaded(
                QuizSessionPreview.NothingDue(
                    nextDueIn = 9.hours,
                    dueTomorrowCount = 18,
                    pool = PoolCounts(queued = 0, active = 140, formsNeedReview = 0),
                ),
            ),
            limits = NewCardLimits(newPerDay = 10, backlogLimit = 100),
            onLimitsChange = {},
            onNavigateUp = {},
            onStart = {},
            onOpenPool = {},
            onCheckForms = {},
            onOpenWordLists = {},
            onFreePractice = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 568)
@Composable
private fun QuizStartLoadingPreview() {
    SvenskaTheme {
        QuizStartScreen(
            state = QuizStartState.Loading,
            limits = NewCardLimits(newPerDay = 10, backlogLimit = 100),
            onLimitsChange = {},
            onNavigateUp = {},
            onStart = {},
            onOpenPool = {},
            onCheckForms = {},
            onOpenWordLists = {},
            onFreePractice = {},
        )
    }
}
