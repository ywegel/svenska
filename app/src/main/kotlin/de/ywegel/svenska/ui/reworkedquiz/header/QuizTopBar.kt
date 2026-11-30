package de.ywegel.svenska.ui.reworkedquiz.header

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.common.IconButton
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * Progress of the session and the ways out of the current card.
 *
 * @param onClose `null` once the session is over and there is nothing left to leave.
 * @param onEditWord Opens the word of the current card for editing, `null` on screens without a word.
 */
@Composable
fun QuizTopBar(
    answeredCount: Int,
    remainingCount: Int,
    onClose: (() -> Unit)?,
    onEditWord: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val total = answeredCount + remainingCount
    val progress by animateFloatAsState(
        targetValue = if (total == 0) 1f else answeredCount.toFloat() / total,
        label = "quiz progress",
    )
    val remainingDescription = pluralStringResource(R.plurals.reworkedQuiz_remaining, remainingCount, remainingCount)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = Spacings.xxs),
        horizontalArrangement = Arrangement.spacedBy(Spacings.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A missing button keeps its space, so the progress bar has the same length on every screen of a session
        onClose?.let { IconButton(SvenskaIcons.Close, stringResource(R.string.reworkedQuiz_close), onClick = it) }
            ?: Spacer(Modifier.size(IconButtonSize))
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.weight(1f))
        Text(
            text = remainingCount.toString(),
            modifier = Modifier
                .padding(horizontal = Spacings.xs)
                .semantics { contentDescription = remainingDescription },
            style = SvenskaTheme.typography.labelLarge,
            color = SvenskaTheme.colors.onSurfaceVariant,
        )
        onEditWord?.let { EditWordMenu(onEditWord = it) } ?: Spacer(Modifier.size(IconButtonSize))
    }
}

private val IconButtonSize = 48.dp

@Composable
private fun EditWordMenu(onEditWord: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(SvenskaIcons.MoreVert, stringResource(R.string.reworkedQuiz_more_options)) { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.reworkedQuiz_edit_word)) },
                onClick = {
                    expanded = false
                    onEditWord()
                },
            )
        }
    }
}

@Preview
@Composable
private fun QuizTopBarPreview() {
    SvenskaTheme {
        QuizTopBar(answeredCount = 12, remainingCount = 26, onClose = {}, onEditWord = {})
    }
}
