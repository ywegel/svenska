package de.ywegel.svenska.ui.reworkedquiz.answer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.domain.quiz.compare.EditStep
import de.ywegel.svenska.ui.reworkedquiz.theme.ratingColors
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/**
 * The input of a quiz card. Once [AnswerFieldState.Answered], the same field shows the result in place, in the color
 * of its rating, so focus and keyboard stay where they are for the next card.
 *
 * @param focusRequester Takes the focus when the field appears. Shared by all cards of a quiz run, so the keyboard stays
 * open from card to card. `null` for fields that only get the focus from the one before, e.g. a second form.
 * @param suffix Fixed text after the input, e.g. "om" in "skriva om", which stays the same in all forms.
 */
// Like Material's own text fields, it needs its value, keyboard and decoration together
@Suppress("detekt:LongParameterList")
@Composable
fun AnswerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    state: AnswerFieldState,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    suffix: String? = null,
) {
    val answered = state as? AnswerFieldState.Answered
    val markStyle = letterMarkStyle
    // The marks are drawn on the aligned text, which is the typed answer with whitespace normalized
    val shownValue = answered?.marks?.joinToString("") { it.typed } ?: value

    if (focusRequester != null) {
        LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    }

    OutlinedTextField(
        value = shownValue,
        // Not readOnly, as a read-only field closes the keyboard. Edits are just ignored once answered.
        onValueChange = { if (answered == null) onValueChange(it) },
        modifier = modifier
            .fillMaxWidth()
            .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier),
        label = { Text(label) },
        suffix = suffix?.let { { Text(it, modifier = Modifier.padding(start = Spacings.xxs)) } },
        trailingIcon = answered?.let {
            { RatingLabel(it.rating, it.note, modifier = Modifier.padding(end = Spacings.m)) }
        },
        visualTransformation = answered?.marks?.let { MarkedLettersTransformation(it, markStyle) }
            ?: VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        singleLine = true,
        shape = if (answered != null) SvenskaTheme.shapes.medium else OutlinedTextFieldDefaults.shape,
        colors = answered?.let { answeredColors(it.rating) } ?: OutlinedTextFieldDefaults.colors(),
    )
}

sealed interface AnswerFieldState {
    data object Editing : AnswerFieldState

    /**
     * @property marks The alignment of the typed answer against the expected one, to mark the wrong letters. `null`
     * if there is nothing to mark, e.g. for a correct or completely wrong answer.
     */
    data class Answered(val rating: FsrsRating, val note: RatingNote?, val marks: List<EditStep>?) : AnswerFieldState
}

@Composable
private fun answeredColors(rating: FsrsRating): TextFieldColors {
    val colors = ratingColors(rating)
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.container,
        unfocusedContainerColor = colors.container,
        focusedTextColor = colors.content,
        unfocusedTextColor = colors.content,
        focusedBorderColor = Color.Transparent,
        unfocusedBorderColor = Color.Transparent,
        focusedLabelColor = colors.content,
        unfocusedLabelColor = colors.content,
        focusedSuffixColor = colors.content,
        unfocusedSuffixColor = colors.content,
        cursorColor = Color.Transparent,
    )
}

private data class MarkedLettersTransformation(val marks: List<EditStep>, val mark: SpanStyle) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val marked = marks.typedWithMarks(mark)
        // Only the styles change, so every offset stays where it is
        return TransformedText(if (marked.text == text.text) marked else text, OffsetMapping.Identity)
    }
}

@Preview
@Composable
private fun AnsweredAnswerFieldPreview() {
    SvenskaTheme {
        AnswerField(
            value = "Wnad",
            onValueChange = {},
            label = "German",
            state = AnswerFieldState.Answered(
                rating = FsrsRating.GOOD,
                note = RatingNote.TYPO,
                marks = listOf(
                    EditStep.Match("W", "W"),
                    EditStep.SwappedLetters("na", "an"),
                    EditStep.Match("d", "d"),
                ),
            ),
            imeAction = ImeAction.Go,
            onImeAction = {},
        )
    }
}
