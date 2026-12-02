package de.ywegel.svenska.ui.reworkedquiz.question

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.ui.common.vocabulary.annotatedWord
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerField
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerFieldState
import de.ywegel.svenska.ui.reworkedquiz.answer.AnsweredTranslationRow
import de.ywegel.svenska.ui.reworkedquiz.forms.ArticleSelector
import de.ywegel.svenska.ui.reworkedquiz.header.FacetChip
import de.ywegel.svenska.ui.reworkedquiz.header.QuizChipRow
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.layout.AdaptiveContent
import de.ywegel.svenska.ui.reworkedquiz.layout.HeightTier
import de.ywegel.svenska.ui.reworkedquiz.layout.PrimaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptCard
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptLabel
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizActionBar
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizPageLayout
import de.ywegel.svenska.ui.reworkedquiz.layout.SecondaryQuizAction
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/**
 * Asks the article and the plural of a noun. The word is shown without its article, as that is asked.
 *
 * @param answeredTranslation The [AnsweredTranslationRow] when the forms are asked right after the translation, `null`
 * if only the forms are asked.
 * @param gender `null` until the user picks one.
 */
@Suppress("detekt:LongParameterList")
@Composable
fun NounFormsQuestionScreen(
    vocabulary: Vocabulary,
    answeredTranslation: (@Composable () -> Unit)?,
    gender: Gender?,
    onGenderSelect: (Gender) -> Unit,
    plural: String,
    onPluralChange: (String) -> Unit,
    onCheck: () -> Unit,
    onRevealForms: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    val facets = listOfNotNull(QuizFacet.DE_SV.takeIf { answeredTranslation != null }, QuizFacet.FORMS)
    val pluralField: @Composable (Modifier) -> Unit = { fieldModifier ->
        AnswerField(
            value = plural,
            onValueChange = onPluralChange,
            label = stringResource(R.string.addEdit_form_noun_plural),
            state = AnswerFieldState.Editing,
            imeAction = PrimaryQuizAction.CHECK.imeAction,
            onImeAction = onCheck,
            modifier = fieldModifier,
            focusRequester = focusRequester,
        )
    }

    QuizPageLayout(
        topBar = topBar,
        chips = { QuizChipRow { FacetChip(facets) } },
        actionBar = {
            QuizActionBar(
                primary = PrimaryQuizAction.CHECK,
                onPrimaryClick = onCheck,
                secondary = SecondaryQuizAction.RevealForms,
                onSecondaryClick = onRevealForms,
            )
        },
        modifier = modifier,
    ) {
        // Measured where the card stops scrolling. Fixed: card paddings, gaps, chips and the field's frame. Text: the
        // card's label and word, the field and the translation row.
        AdaptiveContent(
            compact = NounFormsLayout.INLINE,
            tiers = if (answeredTranslation == null) {
                listOf(
                    HeightTier(NounFormsLayout.CARD_INLINE, fixedHeight = 162.dp, textHeight = 47.dp),
                    HeightTier(NounFormsLayout.CARD, fixedHeight = 226.dp, textHeight = 47.dp),
                )
            } else {
                listOf(
                    HeightTier(NounFormsLayout.CARD_INLINE, fixedHeight = 206.dp, textHeight = 67.dp),
                    HeightTier(NounFormsLayout.CARD, fixedHeight = 270.dp, textHeight = 67.dp),
                )
            },
        ) { layout ->
            NounFormsContent(
                layout = layout,
                vocabulary = vocabulary,
                answeredTranslation = answeredTranslation,
                articleSelector = { ArticleSelector(selected = gender, onSelect = onGenderSelect) },
                pluralField = pluralField,
            )
        }
    }
}

@Composable
private fun NounFormsContent(
    layout: NounFormsLayout,
    vocabulary: Vocabulary,
    answeredTranslation: (@Composable () -> Unit)?,
    articleSelector: @Composable () -> Unit,
    pluralField: @Composable (Modifier) -> Unit,
) {
    val inputsInOneRow: @Composable () -> Unit = {
        // At the bottom, as the field keeps room above its outline for the floating label
        Row(horizontalArrangement = Arrangement.spacedBy(Spacings.xs), verticalAlignment = Alignment.Bottom) {
            articleSelector()
            pluralField(Modifier.weight(1f))
        }
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
        answeredTranslation?.invoke()
        when (layout) {
            NounFormsLayout.INLINE -> {
                // Without the translation above, nothing else says which word is asked
                if (answeredTranslation == null) WordLine(vocabulary)
                // Keeps the inputs right above the keyboard, where the thumbs are
                Spacer(Modifier.weight(1f))
                inputsInOneRow()
            }

            NounFormsLayout.CARD_INLINE -> {
                WordCard(vocabulary, Modifier.weight(1f))
                inputsInOneRow()
            }

            NounFormsLayout.CARD -> {
                WordCard(vocabulary, Modifier.weight(1f))
                // As close as in the one-row layout, as the field adds room for its label above its outline
                Column(verticalArrangement = Arrangement.spacedBy(Spacings.xs)) {
                    articleSelector()
                    pluralField(Modifier)
                }
            }
        }
    }
}

private enum class NounFormsLayout {
    /** Article and plural in one row under the translation, for when the keyboard leaves little room. */
    INLINE,

    /** The word large on a card, article and plural in one row below. */
    CARD_INLINE,

    /** The word large on a card, article and plural stacked below, so the plural field gets the full width. */
    CARD,
}

@Composable
private fun WordCard(vocabulary: Vocabulary, modifier: Modifier) {
    PromptCard(framed = true, modifier = modifier) {
        PromptLabel(stringResource(R.string.reworkedQuiz_forms_of))
        Text(vocabulary.annotatedWord, style = SvenskaTheme.typography.displayMedium)
    }
}

@Composable
private fun WordLine(vocabulary: Vocabulary) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacings.xs)) {
        PromptLabel(stringResource(R.string.reworkedQuiz_forms_of), modifier = Modifier.alignByBaseline())
        Text(
            text = vocabulary.annotatedWord,
            modifier = Modifier.alignByBaseline(),
            style = SvenskaTheme.typography.titleLarge,
        )
    }
}

private val previewNoun = Vocabulary(
    word = "nyckel",
    translation = "der Schlüssel",
    gender = Gender.Ultra,
    wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.AR),
    form1 = "nyckeln",
    form2 = "nycklar",
    form3 = "nycklarna",
    containerId = 0,
)

// Top bar, chips and action bar take 172 dp, 179 dp at font scale 1.3. So the content is 265, 280 and 345 dp, around
// the tiers at 273 and 337 dp, and 300 and 366 dp with the larger font, just above its 293 and 357 dp.
@Preview(widthDp = 360, heightDp = 437)
@Preview(widthDp = 360, heightDp = 452)
@Preview(widthDp = 360, heightDp = 517)
@Preview(widthDp = 360, heightDp = 479, fontScale = 1.3f)
@Preview(widthDp = 360, heightDp = 545, fontScale = 1.3f)
@Composable
private fun NounFormsAfterWrongTranslationPreview() {
    SvenskaTheme {
        NounFormsQuestionScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = previewNoun,
            answeredTranslation = {
                AnsweredTranslationRow(
                    prompt = previewNoun.translation,
                    wrongAnswer = "lås",
                    expected = previewNoun.word,
                    rating = FsrsRating.AGAIN,
                    onActuallyCorrect = {},
                )
            },
            gender = Gender.Ultra,
            onGenderSelect = {},
            plural = "nyckl",
            onPluralChange = {},
            onCheck = {},
            onRevealForms = {},
        ) {
            QuizTopBar(answeredCount = 15, remainingCount = 23, onClose = {}, onEditWord = {})
        }
    }
}

// The content is 200, 258 and 278 dp, around the tiers at 209 and 273 dp
@Preview(widthDp = 360, heightDp = 372)
@Preview(widthDp = 360, heightDp = 430)
@Preview(widthDp = 360, heightDp = 450)
@Composable
private fun NounFormsOnlyPreview() {
    SvenskaTheme {
        NounFormsQuestionScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = previewNoun,
            answeredTranslation = null,
            gender = null,
            onGenderSelect = {},
            plural = "",
            onPluralChange = {},
            onCheck = {},
            onRevealForms = {},
        ) {
            QuizTopBar(answeredCount = 15, remainingCount = 23, onClose = {}, onEditWord = {})
        }
    }
}
