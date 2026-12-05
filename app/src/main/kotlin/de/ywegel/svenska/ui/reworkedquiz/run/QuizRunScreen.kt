package de.ywegel.svenska.ui.reworkedquiz.run

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import de.ywegel.svenska.domain.quiz.run.QuizRunState
import de.ywegel.svenska.domain.quiz.run.SessionStats
import de.ywegel.svenska.navigation.ReworkedQuizGraph
import de.ywegel.svenska.ui.reworkedquiz.header.LeaveQuizDialog
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.session.SessionBreakScreen
import de.ywegel.svenska.ui.reworkedquiz.session.SessionSummaryScreen

// TODO: Estimate the time of a session and plan tomorrow, the overviews show these until then
private const val MINUTES_PLACEHOLDER = 0
private const val DUE_TOMORROW_PLACEHOLDER = 0
private const val NEW_PER_DAY_PLACEHOLDER = 0

/**
 * Runs a quiz session over the whole pool. Every card, the break and the summary are states of this one screen.
 *
 * Leaving in the middle of a card asks first. The ViewModel saves what the card shown has answered so far.
 */
@Destination<ReworkedQuizGraph>
@Composable
fun QuizRunScreen(navigator: DestinationsNavigator, viewModel: QuizRunViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var leaving by rememberSaveable { mutableStateOf(false) }

    val running = state as? QuizRunState.Running
    BackHandler(enabled = running != null) { leaving = true }
    if (leaving && running != null) {
        LeaveQuizDialog(
            stillDueCount = running.stillDueWhenLeft,
            onKeepGoing = { leaving = false },
            onLeave = { navigator.navigateUp() },
        )
    }

    when (val current = state) {
        QuizRunState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        // A new card, a repeat of the same word included, starts with empty fields
        is QuizRunState.Running -> key(current.session.answeredCount) {
            QuizStepContent(
                step = current.step,
                onCheckTranslation = viewModel::onCheckTranslation,
                onCheckForms = viewModel::onCheckForms,
                onRevealAnswer = viewModel::onRevealAnswer,
                onRevealForms = viewModel::onRevealForms,
                onOverride = viewModel::onOverride,
                onUndoOverride = viewModel::onUndoOverride,
                onNext = viewModel::onNext,
            ) {
                QuizTopBar(
                    answeredCount = current.session.answeredCount,
                    remainingCount = current.session.remainingCount,
                    onClose = { leaving = true },
                    // TODO: Open the word for editing, once the session can skip an edited word
                    onEditWord = null,
                )
            }
        }

        is QuizRunState.Break -> SessionBreakScreen(
            rightCount = current.stats.rightCount,
            toRepeatCount = current.stats.toRepeatCount,
            newCount = current.stats.newCount,
            stillOpenCount = current.session.remainingCount,
            stillOpenMinutes = MINUTES_PLACEHOLDER,
            onContinue = viewModel::onContinue,
            onFinish = viewModel::onFinish,
            modifier = Modifier.testTag(QuizTestTags.BREAK),
        ) {
            // Nothing is open between rounds, so closing needs no question
            QuizTopBar(
                answeredCount = current.session.answeredCount,
                remainingCount = current.session.remainingCount,
                onClose = { navigator.navigateUp() },
                onEditWord = null,
            )
        }

        is QuizRunState.Summary -> Summary(current.stats, onDone = { navigator.navigateUp() })
    }
}

@Composable
private fun Summary(stats: SessionStats, onDone: () -> Unit) {
    SessionSummaryScreen(
        rightCount = stats.rightCount,
        repeatedCount = stats.toRepeatCount,
        newWordsCount = stats.newWordsCount,
        newFormsCount = stats.newFormsCount,
        minutes = MINUTES_PLACEHOLDER,
        dueTomorrowCount = DUE_TOMORROW_PLACEHOLDER,
        newPerDay = NEW_PER_DAY_PLACEHOLDER,
        onDone = onDone,
        modifier = Modifier.testTag(QuizTestTags.SUMMARY),
    ) {
        // Nothing is left, the progress bar is full
        QuizTopBar(answeredCount = 0, remainingCount = 0, onClose = null, onEditWord = null)
    }
}
