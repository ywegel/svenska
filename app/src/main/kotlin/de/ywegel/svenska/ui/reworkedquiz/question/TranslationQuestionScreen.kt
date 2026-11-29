package de.ywegel.svenska.ui.reworkedquiz.question

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.domain.quiz.FORMS_UNLOCK_STREAK
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerField
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerFieldState
import de.ywegel.svenska.ui.reworkedquiz.header.FacetChip
import de.ywegel.svenska.ui.reworkedquiz.header.FormsNeedReviewChip
import de.ywegel.svenska.ui.reworkedquiz.header.QuizChipRow
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.header.WordGroupChip
import de.ywegel.svenska.ui.reworkedquiz.layout.AdaptiveContent
import de.ywegel.svenska.ui.reworkedquiz.layout.HeightTier
import de.ywegel.svenska.ui.reworkedquiz.layout.PrimaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptCard
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptLabel
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizActionBar
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizPageLayout
import de.ywegel.svenska.ui.reworkedquiz.layout.SecondaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.word.SwedishPromptWord
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * Asks the translation of a word. The keyboard is open, so the prompt takes the height that is left above the field:
 * on a card if there is room, with the way to its forms if there is even more.
 */
@Suppress("detekt:LongParameterList")
@Composable
fun TranslationQuestionScreen(
    vocabulary: Vocabulary,
    question: TranslationQuestion,
    answer: String,
    onAnswerChange: (String) -> Unit,
    onCheck: () -> Unit,
    onShowAnswer: () -> Unit,
    onFormsNeedReviewClick: () -> Unit,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    val streak = (question as? TranslationQuestion.SvDe)?.rightInARow

    QuizPageLayout(
        topBar = topBar,
        chips = {
            QuizChipRow {
                FacetChip(question.facets)
                WordGroupChip(vocabulary.wordGroup, revealSubgroup = false)
                if (vocabulary.formsNeedReview) FormsNeedReviewChip(onClick = onFormsNeedReviewClick)
            }
        },
        actionBar = {
            QuizActionBar(
                primary = PrimaryQuizAction.CHECK,
                onPrimaryClick = onCheck,
                secondary = SecondaryQuizAction.ShowAnswer,
                onSecondaryClick = onShowAnswer,
            )
        },
        modifier = modifier,
    ) {
        AdaptiveContent(
            compact = QuestionLayout.PLAIN,
            tiers = listOfNotNull(
                // Text: label, the word in its largest style and the field
                HeightTier(QuestionLayout.CARD, fixedHeight = 148.dp, textHeight = 104.dp),
                // Text: the line under the streak dots on top
                streak?.let { HeightTier(QuestionLayout.CARD_WITH_STREAK, fixedHeight = 192.dp, textHeight = 120.dp) },
            ),
        ) { layout ->
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
                PromptCard(framed = layout != QuestionLayout.PLAIN, modifier = Modifier.weight(1f)) {
                    if (layout != QuestionLayout.PLAIN) PromptLabel(question.promptLabel())
                    QuestionPrompt(vocabulary, question, style = question.promptStyle(layout))
                    if (layout == QuestionLayout.CARD_WITH_STREAK && streak != null) {
                        StreakHint(rightInARow = streak, modifier = Modifier.padding(top = Spacings.m))
                    }
                }
                AnswerField(
                    value = answer,
                    onValueChange = onAnswerChange,
                    label = question.answerLabel(),
                    state = AnswerFieldState.Editing,
                    imeAction = PrimaryQuizAction.CHECK.imeAction,
                    onImeAction = onCheck,
                )
            }
        }
    }
}

private enum class QuestionLayout {
    /** Only the word above the field, for when the keyboard leaves little room. */
    PLAIN,
    CARD,
    CARD_WITH_STREAK,
}

private val TranslationQuestion.facets: List<QuizFacet>
    get() = when (this) {
        is TranslationQuestion.SvDe -> listOf(QuizFacet.SV_DE)
        is TranslationQuestion.DeSv -> listOfNotNull(QuizFacet.DE_SV, QuizFacet.FORMS.takeIf { withForms })
    }

@Composable
private fun QuestionPrompt(vocabulary: Vocabulary, question: TranslationQuestion, style: TextStyle) {
    when (question) {
        is TranslationQuestion.SvDe -> SwedishPromptWord(vocabulary, style = style)
        is TranslationQuestion.DeSv -> Text(vocabulary.translation, style = style)
    }
}

@Composable
private fun TranslationQuestion.promptLabel(): String = stringResource(
    when (this) {
        is TranslationQuestion.SvDe -> R.string.reworkedQuiz_label_swedish
        is TranslationQuestion.DeSv -> R.string.reworkedQuiz_label_german
    },
)

@Composable
private fun TranslationQuestion.answerLabel(): String = stringResource(
    when (this) {
        is TranslationQuestion.SvDe -> R.string.reworkedQuiz_label_german
        is TranslationQuestion.DeSv -> R.string.reworkedQuiz_label_swedish
    },
)

// German translations are often longer than the Swedish word, so they get a smaller style on the card
@Composable
private fun TranslationQuestion.promptStyle(layout: QuestionLayout): TextStyle = when {
    layout == QuestionLayout.PLAIN -> SvenskaTheme.typography.displaySmall
    this is TranslationQuestion.SvDe -> SvenskaTheme.typography.displayLarge
    else -> SvenskaTheme.typography.displayMedium
}

/** How close the word is to unlocking its forms: one dot per right answer in a row that is needed. */
@Composable
private fun StreakHint(rightInARow: Int, modifier: Modifier = Modifier) {
    val missing = (FORMS_UNLOCK_STREAK - rightInARow).coerceAtLeast(1)
    val description = pluralStringResource(
        R.plurals.reworkedQuiz_streak_description,
        rightInARow,
        rightInARow,
        FORMS_UNLOCK_STREAK,
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Spacings.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(FORMS_UNLOCK_STREAK) { index ->
                val color = if (index < rightInARow) SvenskaTheme.colors.primary else SvenskaTheme.colors.outlineVariant
                Box(Modifier.size(8.dp).background(color, CircleShape))
            }
        }
        Text(
            text = pluralStringResource(R.plurals.reworkedQuiz_streak_hint, missing, missing),
            style = SvenskaTheme.typography.bodySmall,
            color = SvenskaTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private val previewNoun = Vocabulary(
    word = "vägg",
    translation = "die Wand",
    gender = Gender.Ultra,
    wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.AR),
    containerId = 0,
)

// Top bar, chips and action bar take 168 dp, so the content is 230, 280 and 350 dp: below, between and above the tiers
@Preview(widthDp = 360, heightDp = 398)
@Preview(widthDp = 360, heightDp = 448)
@Preview(widthDp = 360, heightDp = 518)
@Preview(widthDp = 360, heightDp = 518, fontScale = 1.3f)
@Composable
private fun SvDeQuestionPreview() {
    SvenskaTheme {
        TranslationQuestionScreen(
            vocabulary = previewNoun,
            question = TranslationQuestion.SvDe(rightInARow = 2),
            answer = "Wnad",
            onAnswerChange = {},
            onCheck = {},
            onShowAnswer = {},
            onFormsNeedReviewClick = {},
        ) {
            QuizTopBar(answeredCount = 12, remainingCount = 26, onClose = {}, onEditWord = {})
        }
    }
}

@Preview(widthDp = 390, heightDp = 520)
@Composable
private fun DeSvFormsNeedReviewQuestionPreview() {
    SvenskaTheme {
        TranslationQuestionScreen(
            vocabulary = previewNoun.copy(word = "klass", translation = "die Klasse", formsNeedReview = true),
            question = TranslationQuestion.DeSv(withForms = false),
            answer = "kla",
            onAnswerChange = {},
            onCheck = {},
            onShowAnswer = {},
            onFormsNeedReviewClick = {},
        ) {
            QuizTopBar(answeredCount = 13, remainingCount = 25, onClose = {}, onEditWord = {})
        }
    }
}
