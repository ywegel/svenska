package de.ywegel.svenska.ui.reworkedquiz.header

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * Asked before the close button of the [QuizTopBar] or back ends the session. Dismissing it keeps the session going.
 */
@Composable
fun LeaveQuizDialog(remainingCount: Int, onKeepGoing: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepGoing,
        title = { Text(stringResource(R.string.reworkedQuiz_leave_title)) },
        text = {
            Text(pluralStringResource(R.plurals.reworkedQuiz_leave_description, remainingCount, remainingCount))
        },
        confirmButton = {
            TextButton(onClick = onLeave) { Text(stringResource(R.string.reworkedQuiz_leave_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onKeepGoing) { Text(stringResource(R.string.reworkedQuiz_leave_keep_going)) }
        },
    )
}

@Preview
@Composable
private fun LeaveQuizDialogPreview() {
    SvenskaTheme {
        LeaveQuizDialog(remainingCount = 26, onKeepGoing = {}, onLeave = {})
    }
}
