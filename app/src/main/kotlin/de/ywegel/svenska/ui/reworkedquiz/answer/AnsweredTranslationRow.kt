package de.ywegel.svenska.ui.reworkedquiz.answer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.reworkedquiz.theme.ratingColors
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/**
 * The translation part of a card that also asks the forms, shrunk to one line once it is answered, so the forms below
 * get the room: "der Schlüssel · lås → nyckel".
 *
 * @param wrongAnswer What the user typed, crossed out. `null` if the answer was right.
 * @param onActuallyCorrect Lets the user override a wrong rating. `null` shows the rating instead, e.g. once the forms
 * are answered too.
 */
@Composable
fun AnsweredTranslationRow(
    prompt: String,
    wrongAnswer: String?,
    expected: String,
    rating: FsrsRating,
    onActuallyCorrect: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = ratingColors(rating)
    val text = buildAnnotatedString {
        append("$prompt · ")
        wrongAnswer?.let {
            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = colors.accent)) { append(it) }
            append(" → ")
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(expected) }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(colors.container, SvenskaTheme.shapes.medium)
            .padding(start = Spacings.m, end = Spacings.xxs),
        horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, modifier = Modifier.weight(1f), style = SvenskaTheme.typography.bodyMedium, color = colors.content)
        if (onActuallyCorrect != null) {
            TextButton(
                onClick = onActuallyCorrect,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
            ) {
                Text(stringResource(R.string.reworkedQuiz_action_actually_correct))
            }
        } else {
            RatingLabel(rating, note = null, modifier = Modifier.padding(end = Spacings.s))
        }
    }
}

@Preview
@Composable
private fun AnsweredTranslationRowPreview() {
    SvenskaTheme {
        AnsweredTranslationRow(
            prompt = "der Schlüssel",
            wrongAnswer = "lås",
            expected = "nyckel",
            rating = FsrsRating.AGAIN,
            onActuallyCorrect = {},
        )
    }
}
