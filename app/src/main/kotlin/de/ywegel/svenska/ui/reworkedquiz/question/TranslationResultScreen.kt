package de.ywegel.svenska.ui.reworkedquiz.question

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.compare.EditStep
import de.ywegel.svenska.domain.quiz.step.TranslationQuestion
import de.ywegel.svenska.domain.quiz.step.facets
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerField
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerFieldState
import de.ywegel.svenska.ui.reworkedquiz.answer.RatingNote
import de.ywegel.svenska.ui.reworkedquiz.answer.expectedWithMarks
import de.ywegel.svenska.ui.reworkedquiz.answer.letterMarkStyle
import de.ywegel.svenska.ui.reworkedquiz.forms.FormsLine
import de.ywegel.svenska.ui.reworkedquiz.forms.FormsLineStyle
import de.ywegel.svenska.ui.reworkedquiz.header.FacetChip
import de.ywegel.svenska.ui.reworkedquiz.header.QuizChipRow
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.header.WordGroupChip
import de.ywegel.svenska.ui.reworkedquiz.layout.AdaptiveContent
import de.ywegel.svenska.ui.reworkedquiz.layout.HeightTier
import de.ywegel.svenska.ui.reworkedquiz.layout.PrimaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptCard
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizPageLayout
import de.ywegel.svenska.ui.reworkedquiz.layout.ResultActionBar
import de.ywegel.svenska.ui.reworkedquiz.word.SwedishPromptWord
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/**
 * The answer of a translation card in the same field it was typed into, so the keyboard stays open for the next card.
 * Above it the word with the solution, the letters the user got wrong marked. Phrases say how they are checked instead
 * of showing forms.
 *
 * @param result The rating the card gets on [onNext], an override already applied.
 * @param isOverridden The user changed the rating, so the way back is offered instead of another override.
 * @param availableOverride The override the check offers, `null` if there is none or it is already overridden.
 * @param snackbarHost Shows e.g. "Counted as right" after an override, right above the next step.
 */
@Suppress("detekt:LongParameterList")
@Composable
fun TranslationResultScreen(
    vocabulary: Vocabulary,
    question: TranslationQuestion,
    answer: String,
    result: AnswerFieldState.Answered,
    isOverridden: Boolean,
    availableOverride: RatingOverride?,
    onNext: () -> Unit,
    onOverride: (RatingOverride) -> Unit,
    onUndoOverride: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    snackbarHost: @Composable () -> Unit = {},
    topBar: @Composable () -> Unit,
) {
    val footnote = vocabulary.resultFootnote()

    QuizPageLayout(
        topBar = topBar,
        chips = {
            QuizChipRow {
                FacetChip(question.facets)
                WordGroupChip(vocabulary.wordGroup, revealSubgroup = true)
            }
        },
        actionBar = {
            ResultActionBar(availableOverride, isOverridden, onNext, onOverride, onUndoOverride)
        },
        modifier = modifier,
        snackbarHost = snackbarHost,
    ) {
        AdaptiveContent(
            compact = ResultLayout.PLAIN,
            tiers = listOf(
                // Fixed: card paddings, divider, gaps and the field. Text: prompt, solution and the footnote.
                if (footnote == null) {
                    HeightTier(ResultLayout.CARD, fixedHeight = 169.dp, textHeight = 88.dp)
                } else {
                    HeightTier(ResultLayout.CARD, fixedHeight = 181.dp, textHeight = 108.dp)
                },
            ),
        ) { layout ->
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
                ResultPromptCard(vocabulary, question, result.marks, footnote, layout, Modifier.weight(1f))
                AnswerField(
                    value = answer,
                    onValueChange = {},
                    label = question.answerLabel(),
                    state = result,
                    imeAction = PrimaryQuizAction.NEXT.imeAction,
                    onImeAction = onNext,
                    focusRequester = focusRequester,
                )
            }
        }
    }
}

@Suppress("detekt:LongParameterList")
@Composable
private fun ResultPromptCard(
    vocabulary: Vocabulary,
    question: TranslationQuestion,
    marks: List<EditStep>?,
    footnote: ResultFootnote?,
    layout: ResultLayout,
    modifier: Modifier,
) {
    val framed = layout == ResultLayout.CARD
    val textAlign = if (framed) TextAlign.Center else TextAlign.Start
    PromptCard(framed = framed, modifier = modifier) {
        ResultPrompt(vocabulary, question, style = question.resultPromptStyle(layout))
        if (framed) HorizontalDivider(modifier = Modifier.width(64.dp).padding(vertical = Spacings.s))
        Solution(
            vocabulary = vocabulary,
            question = question,
            marks = marks,
            style = if (framed) SvenskaTheme.typography.headlineMedium else SvenskaTheme.typography.headlineSmall,
            textAlign = textAlign,
        )
        footnote?.let { ResultFootnote(it, vocabulary.word, textAlign) }
    }
}

private enum class ResultLayout {
    /** The word and its solution above the field without a card, for when the keyboard leaves little room. */
    PLAIN,
    CARD,
}

/** What is shown under the solution: the faint forms of a word, or how a phrase is checked. */
private sealed interface ResultFootnote {
    data class Forms(val forms: List<String>) : ResultFootnote

    data object PhraseCheck : ResultFootnote
}

private fun Vocabulary.resultFootnote(): ResultFootnote? {
    if (wordGroup == WordGroup.Other) return ResultFootnote.PhraseCheck
    return listOfNotNull(form1, form2, form3).takeIf { it.isNotEmpty() }?.let { ResultFootnote.Forms(it) }
}

@Composable
private fun ResultPrompt(vocabulary: Vocabulary, question: TranslationQuestion, style: TextStyle) {
    when (question) {
        is TranslationQuestion.SvDe -> SwedishPromptWord(vocabulary, style = style)
        is TranslationQuestion.DeSv -> Text(vocabulary.translation, style = style)
    }
}

/** The expected answer, with the letters marked that the user typed wrong or missed. */
@Composable
private fun Solution(
    vocabulary: Vocabulary,
    question: TranslationQuestion,
    marks: List<EditStep>?,
    style: TextStyle,
    textAlign: TextAlign,
) {
    val marked = marks?.expectedWithMarks(letterMarkStyle)
    when (question) {
        is TranslationQuestion.SvDe -> Text(
            text = marked ?: AnnotatedString(vocabulary.translation),
            style = style,
            textAlign = textAlign,
        )
        is TranslationQuestion.DeSv -> if (marked != null) {
            SwedishPromptWord(vocabulary, style = style, word = marked)
        } else {
            SwedishPromptWord(vocabulary, style = style)
        }
    }
}

@Composable
private fun ResultFootnote(footnote: ResultFootnote, baseWord: String, textAlign: TextAlign) {
    when (footnote) {
        is ResultFootnote.Forms -> FormsLine(
            lemma = null,
            baseWord = baseWord,
            forms = footnote.forms,
            style = FormsLineStyle.SUBTLE,
            textStyle = SvenskaTheme.typography.bodyMedium,
        )

        ResultFootnote.PhraseCheck -> Text(
            text = stringResource(R.string.reworkedQuiz_phrase_hint),
            style = SvenskaTheme.typography.bodySmall,
            color = SvenskaTheme.colors.onSurfaceVariant,
            textAlign = textAlign,
        )
    }
}

// German translations and phrases are often longer than a Swedish word, so they get a smaller style
@Composable
private fun TranslationQuestion.resultPromptStyle(layout: ResultLayout): TextStyle = when {
    layout == ResultLayout.PLAIN -> SvenskaTheme.typography.displaySmall
    this is TranslationQuestion.SvDe -> SvenskaTheme.typography.displayMedium
    else -> SvenskaTheme.typography.headlineLarge
}

/** Shown in the snackbar host of the run screen after "I was right": the word may lack this meaning. */
@Composable
fun CountedAsRightSnackbar(onEditWord: () -> Unit, modifier: Modifier = Modifier) {
    Snackbar(
        modifier = modifier.padding(Spacings.s),
        action = {
            TextButton(onClick = onEditWord) { Text(stringResource(R.string.reworkedQuiz_edit_word)) }
        },
    ) {
        Text(stringResource(R.string.reworkedQuiz_counted_as_right))
    }
}

private val previewNoun = Vocabulary(
    word = "vägg",
    translation = "die Wand",
    gender = Gender.Ultra,
    wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.AR),
    form1 = "väggen",
    form2 = "väggar",
    form3 = "väggarna",
    containerId = 0,
)

private val typoResult = AnswerFieldState.Answered(
    rating = FsrsRating.GOOD,
    note = RatingNote.TYPO,
    marks = listOf(
        EditStep.Match("die W", "die W"),
        EditStep.SwappedLetters("na", "an"),
        EditStep.Match("d", "d"),
    ),
)

// Top bar, chips and action bar take 168 dp, so the content is 230 and 350 dp: below and above the card tier
@Preview(widthDp = 360, heightDp = 398)
@Preview(widthDp = 360, heightDp = 518)
@Preview(widthDp = 360, heightDp = 518, fontScale = 1.3f)
@Composable
private fun TypoResultPreview() {
    SvenskaTheme {
        TranslationResultScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = previewNoun,
            question = TranslationQuestion.SvDe(rightInARow = 2),
            answer = "die Wnad",
            result = typoResult,
            isOverridden = false,
            availableOverride = RatingOverride.EASY,
            onNext = {},
            onOverride = {},
            onUndoOverride = {},
        ) {
            QuizTopBar(answeredCount = 12, remainingCount = 26, onClose = {}, onEditWord = {})
        }
    }
}

@Preview(widthDp = 390, heightDp = 520)
@Composable
private fun OverriddenResultPreview() {
    SvenskaTheme {
        TranslationResultScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = previewNoun.copy(
                word = "klass",
                translation = "die Klasse",
                wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.ER),
                form1 = "klassen",
                form2 = "klasser",
                form3 = "klasserna",
            ),
            question = TranslationQuestion.SvDe(rightInARow = null),
            answer = "Schulklasse",
            result = AnswerFieldState.Answered(FsrsRating.GOOD, RatingNote.OVERRIDDEN, marks = null),
            isOverridden = true,
            availableOverride = null,
            onNext = {},
            onOverride = {},
            onUndoOverride = {},
            snackbarHost = { CountedAsRightSnackbar(onEditWord = {}) },
        ) {
            QuizTopBar(answeredCount = 13, remainingCount = 25, onClose = {}, onEditWord = {})
        }
    }
}

@Preview(widthDp = 390, heightDp = 520)
@Composable
private fun PhraseResultPreview() {
    SvenskaTheme {
        TranslationResultScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = Vocabulary(
                word = "Hur mår du?",
                translation = "Wie geht es dir?",
                wordGroup = WordGroup.Other,
                containerId = 0,
            ),
            question = TranslationQuestion.DeSv(formsQuestion = null),
            answer = "hur mar du",
            result = AnswerFieldState.Answered(
                rating = FsrsRating.HARD,
                note = RatingNote.TYPO,
                marks = listOf(
                    EditStep.Match("hur m", "Hur m"),
                    EditStep.WrongLetter("a", "å"),
                    EditStep.Match("r du", "r du?"),
                ),
            ),
            isOverridden = false,
            availableOverride = RatingOverride.ACTUALLY_CORRECT,
            onNext = {},
            onOverride = {},
            onUndoOverride = {},
        ) {
            QuizTopBar(answeredCount = 22, remainingCount = 16, onClose = {}, onEditWord = {})
        }
    }
}
