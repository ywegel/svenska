package de.ywegel.svenska.ui.reworkedquiz.answer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import de.ywegel.svenska.domain.quiz.compare.EditStep
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** Highlights the letters that differ between the typed and the expected answer. */
val letterMarkStyle: SpanStyle
    @ReadOnlyComposable
    @Composable
    get() = SpanStyle(
        background = SvenskaTheme.colors.tertiaryContainer,
        color = SvenskaTheme.colors.onTertiaryContainer,
    )

/** The answer as typed, with the letters that are wrong or extra marked: "W[na]d". */
fun List<EditStep>.typedWithMarks(mark: SpanStyle): AnnotatedString = withMarks(mark) { it.typed }

/** The expected answer, with the letters the user got wrong or missed marked: "W[an]d". */
fun List<EditStep>.expectedWithMarks(mark: SpanStyle): AnnotatedString = withMarks(mark) { it.expected }

private fun List<EditStep>.withMarks(mark: SpanStyle, side: (EditStep) -> String) = buildAnnotatedString {
    forEach { step ->
        if (step is EditStep.Match) append(side(step)) else withStyle(mark) { append(side(step)) }
    }
}
