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
 *
 * @param stillDueCount The cards that stay due after leaving, 0 if the result of the last one is shown.
 */
@Composable
fun LeaveQuizDialog(stillDueCount: Int, onKeepGoing: () -> Unit, onLeave: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepGoing,
        title = { Text(stringResource(R.string.reworkedQuiz_leave_title)) },
        text = {
            Text(
                if (stillDueCount == 0) {
                    stringResource(R.string.reworkedQuiz_leave_description_all_answered)
                } else {
                    pluralStringResource(R.plurals.reworkedQuiz_leave_description, stillDueCount, stillDueCount)
                },
            )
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
        LeaveQuizDialog(stillDueCount = 26, onKeepGoing = {}, onLeave = {})
    }
}
