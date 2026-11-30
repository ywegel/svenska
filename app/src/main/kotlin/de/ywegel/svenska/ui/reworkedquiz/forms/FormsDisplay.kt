package de.ywegel.svenska.ui.reworkedquiz.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.domain.words.splitAtChange
import de.ywegel.svenska.ui.common.vocabulary.article
import de.ywegel.svenska.ui.common.vocabulary.formLabels
import de.ywegel.svenska.ui.reworkedquiz.theme.groupEndingColor
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

private const val SEPARATOR = " · "

enum class FormsLineStyle {
    /** Faint, for a reminder of the forms after a translation card. */
    SUBTLE,

    /** The changing part of each form in the group color, for when the forms were asked. */
    HIGHLIGHTED,
}

data class LabeledForm(val label: String, val form: String)

/**
 * All forms in one line: "en nyckel · nyckeln · nycklar · nycklarna".
 *
 * @param lemma Shown first and never highlighted, as it is what the forms change from. `null` to only show the forms.
 * @param baseWord The word the forms are compared against to find the part that changes.
 */
@Composable
fun FormsLine(
    lemma: String?,
    baseWord: String,
    forms: List<String>,
    style: FormsLineStyle,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val endingStyle = SpanStyle(color = groupEndingColor, fontWeight = FontWeight.Bold)
    val text = buildAnnotatedString {
        lemma?.let { append(it + SEPARATOR) }
        forms.forEachIndexed { index, form ->
            if (index > 0) append(SEPARATOR)
            when (style) {
                FormsLineStyle.SUBTLE -> append(form)
                FormsLineStyle.HIGHLIGHTED -> append(form.withHighlightedChange(baseWord, endingStyle))
            }
        }
    }
    val color = when (style) {
        FormsLineStyle.SUBTLE -> SvenskaTheme.colors.outline
        FormsLineStyle.HIGHLIGHTED -> SvenskaTheme.colors.onSurface
    }

    Text(text, modifier = modifier, style = textStyle, color = color)
}

/**
 * The forms in two columns with their labels, for when there is room to read them one by one.
 *
 * @param rowSpacing Between the rows, smaller where the grid shares the room with more.
 */
@Composable
fun FormsGrid(
    lemma: LabeledForm,
    baseWord: String,
    forms: List<LabeledForm>,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    rowSpacing: Dp = Spacings.m,
) {
    val endingStyle = SpanStyle(color = groupEndingColor, fontWeight = FontWeight.Bold)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacings.m),
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
        maxItemsInEachRow = 2,
    ) {
        FormCell(lemma.label, AnnotatedString(lemma.form), textStyle, Modifier.weight(1f))
        forms.forEach {
            FormCell(it.label, it.form.withHighlightedChange(baseWord, endingStyle), textStyle, Modifier.weight(1f))
        }
    }
}

@Composable
private fun FormCell(label: String, form: AnnotatedString, textStyle: TextStyle, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(label, style = SvenskaTheme.typography.labelMedium, color = SvenskaTheme.colors.onSurfaceVariant)
        Text(form, style = textStyle)
    }
}

/** [FormsGrid] with the forms of the [vocabulary] and their names, its base form with the article for nouns. */
@Composable
fun VocabularyFormsGrid(
    vocabulary: Vocabulary,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    rowSpacing: Dp = Spacings.m,
) {
    val labels = formLabels(vocabulary.wordGroup) ?: return
    val forms = labels.forms
        .zip(listOf(vocabulary.form1, vocabulary.form2, vocabulary.form3))
        .mapNotNull { (label, form) -> form?.let { LabeledForm(label, it) } }

    FormsGrid(
        lemma = LabeledForm(labels.base, vocabulary.lemma),
        baseWord = vocabulary.word,
        forms = forms,
        textStyle = textStyle,
        modifier = modifier,
        rowSpacing = rowSpacing,
    )
}

/** [FormsLine] with all forms of the [vocabulary], their changing parts highlighted. */
@Composable
fun VocabularyFormsLine(vocabulary: Vocabulary, textStyle: TextStyle, modifier: Modifier = Modifier) {
    FormsLine(
        lemma = vocabulary.lemma,
        baseWord = vocabulary.word,
        forms = listOfNotNull(vocabulary.form1, vocabulary.form2, vocabulary.form3),
        style = FormsLineStyle.HIGHLIGHTED,
        textStyle = textStyle,
        modifier = modifier,
    )
}

/** The base form the other forms change from, with its article for nouns: "en nyckel". */
private val Vocabulary.lemma: String
    @Composable get() = gender?.takeIf { wordGroup is WordGroup.Noun }?.let { "${it.article()} $word" } ?: word

private fun String.withHighlightedChange(baseWord: String, endingStyle: SpanStyle) = buildAnnotatedString {
    val (shared, changed) = splitAtChange(baseWord)
    append(shared)
    withStyle(endingStyle) { append(changed) }
}

@Preview
@Composable
private fun FormsPreview() {
    SvenskaTheme {
        Column(verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
            FormsLine(
                lemma = "en nyckel",
                baseWord = "nyckel",
                forms = listOf("nyckeln", "nycklar", "nycklarna"),
                style = FormsLineStyle.HIGHLIGHTED,
                textStyle = SvenskaTheme.typography.titleMedium,
            )
            FormsGrid(
                lemma = LabeledForm("Singular", "en nyckel"),
                baseWord = "nyckel",
                forms = listOf(
                    LabeledForm("Definite", "nyckeln"),
                    LabeledForm("Plural", "nycklar"),
                    LabeledForm("Plural, definite", "nycklarna"),
                ),
                textStyle = SvenskaTheme.typography.titleLarge,
            )
        }
    }
}
