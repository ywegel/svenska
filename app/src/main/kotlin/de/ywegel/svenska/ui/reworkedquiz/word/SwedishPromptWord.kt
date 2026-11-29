package de.ywegel.svenska.ui.reworkedquiz.word

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.ui.common.vocabulary.annotatedWord
import de.ywegel.svenska.ui.common.vocabulary.article
import de.ywegel.svenska.ui.theme.SvenskaTheme

private const val ARTICLE_SCALE = 0.6f

/**
 * The Swedish word with its article or "att" in front, smaller and muted: "en vägg", "att skriva om". The user types
 * the word without them, so they only help to recognise it.
 *
 * @param word The word itself, e.g. with the letters marked that the user got wrong.
 */
@Composable
fun SwedishPromptWord(
    vocabulary: Vocabulary,
    style: TextStyle,
    modifier: Modifier = Modifier,
    word: AnnotatedString = vocabulary.annotatedWord,
) {
    val marker = when (vocabulary.wordGroup) {
        is WordGroup.Noun -> vocabulary.gender?.article()
        is WordGroup.Verb -> stringResource(R.string.reworkedQuiz_infinitive_marker)
        WordGroup.Adjective, WordGroup.Other -> null
    }
    val markerStyle = SpanStyle(fontSize = style.fontSize * ARTICLE_SCALE, color = SvenskaTheme.colors.onSurfaceVariant)

    Text(
        text = buildAnnotatedString {
            marker?.let { withStyle(markerStyle) { append("$it ") } }
            append(word)
        },
        modifier = modifier,
        style = style,
    )
}

@Preview
@Composable
private fun SwedishPromptWordPreview() {
    SvenskaTheme {
        SwedishPromptWord(
            vocabulary = Vocabulary(
                word = "vägg",
                translation = "Wand",
                gender = Gender.Ultra,
                wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.AR),
                containerId = 0,
            ),
            style = SvenskaTheme.typography.displayMedium,
        )
    }
}
