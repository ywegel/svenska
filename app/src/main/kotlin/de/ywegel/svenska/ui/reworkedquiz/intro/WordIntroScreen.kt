package de.ywegel.svenska.ui.reworkedquiz.intro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.ui.reworkedquiz.forms.FormsLine
import de.ywegel.svenska.ui.reworkedquiz.forms.FormsLineStyle
import de.ywegel.svenska.ui.reworkedquiz.header.NewCardChip
import de.ywegel.svenska.ui.reworkedquiz.header.NewCardKind
import de.ywegel.svenska.ui.reworkedquiz.header.QuizChipRow
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.header.WordGroupChip
import de.ywegel.svenska.ui.reworkedquiz.layout.PrimaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptCard
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptLabel
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizActionBar
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizPageLayout
import de.ywegel.svenska.ui.reworkedquiz.word.SwedishPromptWord
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * Shows a new word once before it is asked. Nothing to type, the word comes back as a real card a few cards later.
 *
 * @param numberToday Which of today's new cards this is, counted against [dailyLimit].
 */
@Composable
fun WordIntroScreen(
    vocabulary: Vocabulary,
    numberToday: Int,
    dailyLimit: Int,
    onGotIt: () -> Unit,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    QuizPageLayout(
        topBar = topBar,
        chips = {
            QuizChipRow {
                NewCardChip(NewCardKind.WORD, numberToday = numberToday, dailyLimit = dailyLimit)
                WordGroupChip(vocabulary.wordGroup, revealSubgroup = true)
            }
        },
        actionBar = {
            QuizActionBar(
                primary = PrimaryQuizAction.GOT_IT,
                onPrimaryClick = onGotIt,
                secondary = null,
                onSecondaryClick = {},
            )
        },
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacings.xs)) {
            PromptCard(framed = true, modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                PromptLabel(stringResource(R.string.reworkedQuiz_label_swedish))
                SwedishPromptWord(vocabulary, style = SvenskaTheme.typography.displayLarge)
                val forms = listOfNotNull(vocabulary.form1, vocabulary.form2, vocabulary.form3)
                if (forms.isNotEmpty()) {
                    FormsLine(
                        lemma = null,
                        baseWord = vocabulary.word,
                        forms = forms,
                        style = FormsLineStyle.SUBTLE,
                        textStyle = SvenskaTheme.typography.bodyLarge,
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = Spacings.xs))
                PromptLabel(stringResource(R.string.reworkedQuiz_label_german))
                Text(vocabulary.translation, style = SvenskaTheme.typography.headlineLarge)
                vocabulary.notes.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = stringResource(R.string.reworkedQuiz_word_intro_note, it),
                        modifier = Modifier.fillMaxWidth().padding(top = Spacings.xs),
                        style = SvenskaTheme.typography.bodyMedium,
                        color = SvenskaTheme.colors.onSurfaceVariant,
                    )
                }
            }
            IntroFootnote(stringResource(R.string.reworkedQuiz_word_intro_again))
        }
    }
}

// 568 dp is what a 360×640 phone leaves without status and navigation bar
@Preview(widthDp = 360, heightDp = 568)
@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 720, fontScale = 1.3f)
@Composable
private fun WordIntroScreenPreview() {
    SvenskaTheme {
        WordIntroScreen(
            topBar = { QuizTopBar(answeredCount = 7, remainingCount = 31, onClose = {}, onEditWord = {}) },
            vocabulary = Vocabulary(
                word = "bil",
                translation = "das Auto",
                gender = Gender.Ultra,
                wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.AR),
                form1 = "bilen",
                form2 = "bilar",
                form3 = "bilarna",
                notes = "also „Wagen“ in everyday speech.",
                containerId = 0,
            ),
            numberToday = 3,
            dailyLimit = 10,
            onGotIt = {},
        )
    }
}
