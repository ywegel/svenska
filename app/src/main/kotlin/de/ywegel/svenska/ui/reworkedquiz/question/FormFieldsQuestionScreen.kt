package de.ywegel.svenska.ui.reworkedquiz.question

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerField
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerFieldState
import de.ywegel.svenska.ui.reworkedquiz.answer.AnsweredTranslationRow
import de.ywegel.svenska.ui.reworkedquiz.header.FacetChip
import de.ywegel.svenska.ui.reworkedquiz.header.QuizChipRow
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.header.WordGroupChip
import de.ywegel.svenska.ui.reworkedquiz.layout.AdaptiveContent
import de.ywegel.svenska.ui.reworkedquiz.layout.HeightTier
import de.ywegel.svenska.ui.reworkedquiz.layout.PrimaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptCard
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizActionBar
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizPageLayout
import de.ywegel.svenska.ui.reworkedquiz.layout.SecondaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.word.SwedishPromptWord
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/**
 * Asks the two forms of a verb (past, supine) or an irregular adjective (neuter, plural) in two fields side by side.
 * Enter in the first field jumps to the second, in the second it checks.
 *
 * @param answeredTranslation The [AnsweredTranslationRow] when the forms are asked right after the translation, `null`
 * if only the forms are asked.
 * @param answers What is typed into the two fields, in their order.
 */
@Suppress("detekt:LongParameterList")
@Composable
fun FormFieldsQuestionScreen(
    vocabulary: Vocabulary,
    answeredTranslation: (@Composable () -> Unit)?,
    answers: List<String>,
    onAnswerChange: (index: Int, answer: String) -> Unit,
    onCheck: () -> Unit,
    onShowForms: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    val facets = listOfNotNull(QuizFacet.DE_SV.takeIf { answeredTranslation != null }, QuizFacet.FORMS)

    QuizPageLayout(
        topBar = topBar,
        chips = {
            QuizChipRow {
                FacetChip(facets)
                WordGroupChip(vocabulary.wordGroup, revealSubgroup = false)
            }
        },
        actionBar = {
            QuizActionBar(
                primary = PrimaryQuizAction.CHECK,
                onPrimaryClick = onCheck,
                secondary = SecondaryQuizAction.ShowForms,
                onSecondaryClick = onShowForms,
            )
        },
        modifier = modifier,
    ) {
        // Measured where the card stops scrolling. Fixed: card paddings, gaps and the fields' frames. Text: the word,
        // translation and note on the card, the fields and the translation row.
        AdaptiveContent(
            compact = FormFieldsLayout.LINE,
            tiers = listOf(
                if (answeredTranslation == null) {
                    HeightTier(FormFieldsLayout.CARD, fixedHeight = 182.dp, textHeight = 70.dp)
                } else {
                    HeightTier(FormFieldsLayout.CARD, fixedHeight = 226.dp, textHeight = 90.dp)
                },
            ),
        ) { layout ->
            FormFieldsContent(layout, vocabulary, answers, onAnswerChange, onCheck, focusRequester, answeredTranslation)
        }
    }
}

@Suppress("detekt:LongParameterList")
@Composable
private fun FormFieldsContent(
    layout: FormFieldsLayout,
    vocabulary: Vocabulary,
    answers: List<String>,
    onAnswerChange: (index: Int, answer: String) -> Unit,
    onCheck: () -> Unit,
    focusRequester: FocusRequester,
    answeredTranslation: (@Composable () -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
        answeredTranslation?.invoke()
        when (layout) {
            FormFieldsLayout.CARD -> WordCard(vocabulary, Modifier.weight(1f))
            FormFieldsLayout.LINE -> {
                // Without the translation above, nothing else says which word is asked
                if (answeredTranslation == null) {
                    SwedishPromptWord(vocabulary, style = SvenskaTheme.typography.titleLarge)
                }
                // Keeps the fields right above the keyboard, where the thumbs are
                Spacer(Modifier.weight(1f))
            }
        }
        FormFields(vocabulary, answers, onAnswerChange, onCheck, focusRequester)
    }
}

private enum class FormFieldsLayout {
    /** Only the fields above the keyboard, the word in one line if the translation row doesn't show it. */
    LINE,

    /** The word large on a card above the fields, with its translation and a hint to the forms. */
    CARD,
}

@Composable
private fun WordCard(vocabulary: Vocabulary, modifier: Modifier) {
    PromptCard(framed = true, modifier = modifier) {
        SwedishPromptWord(vocabulary, style = SvenskaTheme.typography.displayMedium)
        Text(
            text = vocabulary.translation,
            style = SvenskaTheme.typography.bodyLarge,
            color = SvenskaTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        formsHint(vocabulary)?.let {
            Text(
                text = it,
                modifier = Modifier.padding(top = Spacings.xs),
                style = SvenskaTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The present of a verb, which is not asked but helps to find the others. Adjectives are only asked when they are
 * irregular, which is said, so the user doesn't just type the regular forms.
 */
@Composable
private fun formsHint(vocabulary: Vocabulary): AnnotatedString? {
    val muted = SpanStyle(color = SvenskaTheme.colors.onSurfaceVariant)
    return when (vocabulary.wordGroup) {
        is WordGroup.Verb -> vocabulary.form1?.let { present ->
            buildAnnotatedString {
                withStyle(muted) { append(stringResource(R.string.addEdit_form_verb_present) + " ") }
                append(vocabulary.withAffixes(present))
            }
        }

        WordGroup.Adjective -> buildAnnotatedString {
            withStyle(muted) { append(stringResource(R.string.reworkedQuiz_adjective_irregular)) }
        }

        is WordGroup.Noun, WordGroup.Other -> null
    }
}

private fun Vocabulary.withAffixes(form: String) = listOf(wordPrefix, form, wordSuffix)
    .filter { it.isNotBlank() }
    .joinToString(" ")

@Composable
private fun FormFields(
    vocabulary: Vocabulary,
    answers: List<String>,
    onAnswerChange: (index: Int, answer: String) -> Unit,
    onCheck: () -> Unit,
    focusRequester: FocusRequester,
) {
    val focusManager = LocalFocusManager.current
    val labels = fieldLabels(vocabulary.wordGroup)
    val moveToNextField: () -> Unit = { focusManager.moveFocus(FocusDirection.Next) }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacings.xs)) {
        labels.forEachIndexed { index, label ->
            val isLast = index == labels.lastIndex
            AnswerField(
                value = answers.getOrElse(index) { "" },
                onValueChange = { onAnswerChange(index, it) },
                label = label,
                state = AnswerFieldState.Editing,
                imeAction = if (isLast) PrimaryQuizAction.CHECK.imeAction else ImeAction.Next,
                onImeAction = if (isLast) onCheck else moveToNextField,
                modifier = Modifier.weight(1f),
                // The later fields get the focus from the one before
                focusRequester = focusRequester.takeIf { index == 0 },
                suffix = vocabulary.wordSuffix.takeIf { it.isNotBlank() },
            )
        }
    }
}

// The lead word says which form is meant: "har skrivit", "ett litet"
@Composable
private fun fieldLabels(wordGroup: WordGroup): List<String> = when (wordGroup) {
    is WordGroup.Verb -> listOf(
        stringResource(R.string.addEdit_form_verb_past),
        stringResource(R.string.reworkedQuiz_form_supine_with_har),
    )

    WordGroup.Adjective -> listOf(
        stringResource(R.string.reworkedQuiz_form_neuter_with_ett),
        stringResource(R.string.addEdit_form_adjective_plural),
    )

    is WordGroup.Noun, WordGroup.Other -> emptyList()
}

private val previewVerb = Vocabulary(
    word = "skriva",
    wordSuffix = "om",
    translation = "umschreiben",
    wordGroup = WordGroup.Verb(WordGroup.VerbSubgroup.GROUP_4_SPECIAL),
    form1 = "skriver",
    form2 = "skrev",
    form3 = "skrivit",
    containerId = 0,
)

// Top bar, chips and action bar take 172 dp, 179 dp at font scale 1.3. So the content is 245 and 260 dp, around the
// card tier at 252 dp, and 280 dp with the larger font, just above its 273 dp.
@Preview(widthDp = 360, heightDp = 417)
@Preview(widthDp = 360, heightDp = 432)
@Preview(widthDp = 360, heightDp = 459, fontScale = 1.3f)
@Composable
private fun VerbFormsPreview() {
    SvenskaTheme {
        FormFieldsQuestionScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = previewVerb,
            answeredTranslation = null,
            answers = listOf("skrev", ""),
            onAnswerChange = { _, _ -> },
            onCheck = {},
            onShowForms = {},
        ) {
            QuizTopBar(answeredCount = 17, remainingCount = 21, onClose = {}, onEditWord = {})
        }
    }
}

// The content is 320 dp, just above the card tier at 316 dp with the translation row
@Preview(widthDp = 360, heightDp = 492)
@Composable
private fun AdjectiveFormsAfterWrongTranslationPreview() {
    SvenskaTheme {
        FormFieldsQuestionScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = Vocabulary(
                word = "liten",
                translation = "klein",
                wordGroup = WordGroup.Adjective,
                form1 = "litet",
                form2 = "små",
                containerId = 0,
            ),
            answeredTranslation = {
                AnsweredTranslationRow(
                    prompt = "klein",
                    wrongAnswer = "lite",
                    expected = "liten",
                    rating = FsrsRating.AGAIN,
                    onActuallyCorrect = {},
                )
            },
            answers = listOf("litet", "sm"),
            onAnswerChange = { _, _ -> },
            onCheck = {},
            onShowForms = {},
        ) {
            QuizTopBar(answeredCount = 18, remainingCount = 20, onClose = {}, onEditWord = {})
        }
    }
}
