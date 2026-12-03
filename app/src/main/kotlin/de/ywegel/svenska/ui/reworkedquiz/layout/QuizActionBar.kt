package de.ywegel.svenska.ui.reworkedquiz.layout

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * The main step of a quiz card. The keyboard's enter key does the same, so the user can go through a whole session
 * without lifting the keyboard.
 */
enum class PrimaryQuizAction(@StringRes val label: Int, val imeAction: ImeAction) {
    CHECK(R.string.reworkedQuiz_action_check, ImeAction.Done),
    NEXT(R.string.reworkedQuiz_action_next, ImeAction.Go),
    GOT_IT(R.string.reworkedQuiz_action_got_it, ImeAction.Done),
}

/** The small way out next to the primary action, at most one per card. */
sealed interface SecondaryQuizAction {
    data object RevealAnswer : SecondaryQuizAction

    data object RevealForms : SecondaryQuizAction

    data class Override(val override: RatingOverride) : SecondaryQuizAction

    data object Undo : SecondaryQuizAction
}

/** Pinned right above the keyboard. Without a [secondary] action, the primary one spans the whole bar. */
@Composable
fun QuizActionBar(
    primary: PrimaryQuizAction,
    onPrimaryClick: () -> Unit,
    secondary: SecondaryQuizAction?,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(horizontal = Spacings.m),
        horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (secondary != null) {
            TextButton(onClick = onSecondaryClick) { Text(secondary.label()) }
            Spacer(Modifier.weight(1f))
        }
        LargeButton(
            text = stringResource(primary.label),
            onClick = onPrimaryClick,
            // Spanning the bar, its end still sits where the thumb expects the primary action
            modifier = if (secondary == null) Modifier.weight(1f) else Modifier,
            trailingIcon = Icons.AutoMirrored.Outlined.ArrowForward.takeIf { primary == PrimaryQuizAction.NEXT },
        )
    }
}

/**
 * The action bar of a result: next, and the [availableOverride] or the way back once it is overridden.
 *
 * @param availableOverride The override the check offers, `null` if there is none or it is already overridden.
 */
@Composable
fun ResultActionBar(
    availableOverride: RatingOverride?,
    isOverridden: Boolean,
    onNext: () -> Unit,
    onOverride: (RatingOverride) -> Unit,
    onUndoOverride: () -> Unit,
) {
    QuizActionBar(
        primary = PrimaryQuizAction.NEXT,
        onPrimaryClick = onNext,
        secondary = if (isOverridden) {
            SecondaryQuizAction.Undo
        } else {
            availableOverride?.let { SecondaryQuizAction.Override(it) }
        },
        onSecondaryClick = { if (isOverridden) onUndoOverride() else availableOverride?.let(onOverride) },
    )
}

@Composable
private fun SecondaryQuizAction.label(): String = stringResource(
    when (this) {
        SecondaryQuizAction.RevealAnswer -> R.string.reworkedQuiz_action_show_answer
        SecondaryQuizAction.RevealForms -> R.string.reworkedQuiz_action_show_forms
        SecondaryQuizAction.Undo -> R.string.reworkedQuiz_action_undo
        is SecondaryQuizAction.Override -> when (override) {
            RatingOverride.ACTUALLY_CORRECT -> R.string.reworkedQuiz_action_actually_correct
            RatingOverride.EASY -> R.string.reworkedQuiz_action_easy
        }
    },
)

@Preview
@Composable
private fun QuizActionBarPreview() {
    SvenskaTheme {
        QuizActionBar(
            primary = PrimaryQuizAction.NEXT,
            onPrimaryClick = {},
            secondary = SecondaryQuizAction.Override(RatingOverride.EASY),
            onSecondaryClick = {},
        )
    }
}
