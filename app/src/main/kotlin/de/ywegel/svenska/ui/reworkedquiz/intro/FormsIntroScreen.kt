package de.ywegel.svenska.ui.reworkedquiz.intro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.ui.common.vocabulary.article
import de.ywegel.svenska.ui.common.vocabulary.formLabels
import de.ywegel.svenska.ui.reworkedquiz.forms.FormsGrid
import de.ywegel.svenska.ui.reworkedquiz.forms.LabeledForm
import de.ywegel.svenska.ui.reworkedquiz.forms.RuleHint
import de.ywegel.svenska.ui.reworkedquiz.header.NewCardChip
import de.ywegel.svenska.ui.reworkedquiz.header.NewCardKind
import de.ywegel.svenska.ui.reworkedquiz.header.QuizChipRow
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.header.WordGroupChip
import de.ywegel.svenska.ui.reworkedquiz.layout.AdaptiveContent
import de.ywegel.svenska.ui.reworkedquiz.layout.HeightTier
import de.ywegel.svenska.ui.reworkedquiz.layout.PrimaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptCard
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizActionBar
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizCard
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizPageLayout
import de.ywegel.svenska.ui.reworkedquiz.word.SwedishPromptWord
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * Shows the forms of a word the user knows well, once before they are asked along.
 *
 * @param ruleHint The [RuleHint] of the word's group, `null` if no rule fits it.
 */
@Suppress("detekt:LongParameterList")
@Composable
fun FormsIntroScreen(
    vocabulary: Vocabulary,
    numberToday: Int,
    dailyLimit: Int,
    onGotIt: () -> Unit,
    ruleHint: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    QuizPageLayout(
        topBar = topBar,
        chips = {
            QuizChipRow {
                NewCardChip(NewCardKind.FORMS, numberToday = numberToday, dailyLimit = dailyLimit)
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
        AdaptiveContent(
            compact = FormsIntroLayout.RULE_BELOW_CARD,
            // Text: word with lead and translation, the 2×2 forms, three lines of rule and two of details, footnote
            tiers = listOf(
                HeightTier(FormsIntroLayout.RULE_ON_CARD, fixedHeight = 150.dp, textHeight = 320.dp),
            ),
        ) { layout ->
            when (layout) {
                FormsIntroLayout.RULE_ON_CARD -> RuleOnCard(vocabulary, ruleHint)
                FormsIntroLayout.RULE_BELOW_CARD -> RuleBelowCard(vocabulary, ruleHint)
            }
        }
    }
}

private enum class FormsIntroLayout {
    /** The card fills the free height and holds the rule too. */
    RULE_ON_CARD,

    /** The card only holds the forms, the rule follows below it and everything scrolls together. */
    RULE_BELOW_CARD,
}

@Composable
private fun RuleOnCard(vocabulary: Vocabulary, ruleHint: (@Composable () -> Unit)?) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
        IntroducedWord(vocabulary)
        PromptCard(framed = true, modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            LabeledFormsGrid(vocabulary)
            ruleHint?.let {
                HorizontalDivider(modifier = Modifier.padding(vertical = Spacings.xs))
                it()
            }
        }
        IntroFootnote(stringResource(R.string.reworkedQuiz_forms_intro_outro))
    }
}

@Composable
private fun RuleBelowCard(vocabulary: Vocabulary, ruleHint: (@Composable () -> Unit)?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacings.m),
    ) {
        IntroducedWord(vocabulary)
        QuizCard(modifier = Modifier.fillMaxWidth()) {
            LabeledFormsGrid(vocabulary)
        }
        ruleHint?.let {
            Box(modifier = Modifier.padding(horizontal = Spacings.xs)) { it() }
        }
        IntroFootnote(stringResource(R.string.reworkedQuiz_forms_intro_outro))
    }
}

@Composable
private fun IntroducedWord(vocabulary: Vocabulary) {
    Column(modifier = Modifier.padding(horizontal = Spacings.xs)) {
        Text(
            text = stringResource(R.string.reworkedQuiz_forms_intro_lead),
            style = SvenskaTheme.typography.bodyMedium,
            color = SvenskaTheme.colors.onSurfaceVariant,
        )
        SwedishPromptWord(
            vocabulary = vocabulary,
            style = SvenskaTheme.typography.displaySmall,
            modifier = Modifier.padding(top = Spacings.xxs),
        )
        Text(
            text = vocabulary.translation,
            style = SvenskaTheme.typography.bodyLarge,
            color = SvenskaTheme.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun LabeledFormsGrid(vocabulary: Vocabulary) {
    val labels = formLabels(vocabulary.wordGroup) ?: return
    val lemma = vocabulary.gender
        ?.takeIf { vocabulary.wordGroup is WordGroup.Noun }
        ?.let { "${it.article()} ${vocabulary.word}" }
        ?: vocabulary.word
    val forms = labels.forms
        .zip(listOf(vocabulary.form1, vocabulary.form2, vocabulary.form3))
        .mapNotNull { (label, form) -> form?.let { LabeledForm(label, it) } }

    FormsGrid(
        lemma = LabeledForm(labels.base, lemma),
        baseWord = vocabulary.word,
        forms = forms,
        textStyle = SvenskaTheme.typography.headlineMedium,
    )
}

// 568 dp is what a 360×640 phone leaves without status and navigation bar
@Preview(widthDp = 360, heightDp = 568)
@Preview(widthDp = 390, heightDp = 844)
@Preview(widthDp = 360, heightDp = 720, fontScale = 1.3f)
@Composable
private fun FormsIntroScreenPreview() {
    SvenskaTheme {
        FormsIntroScreen(
            topBar = { QuizTopBar(answeredCount = 21, remainingCount = 17, onClose = {}, onEditWord = {}) },
            vocabulary = Vocabulary(
                word = "nyckel",
                translation = "der Schlüssel",
                gender = Gender.Ultra,
                wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.AR),
                form1 = "nyckeln",
                form2 = "nycklar",
                form3 = "nycklarna",
                containerId = 0,
            ),
            numberToday = 4,
            dailyLimit = 10,
            onGotIt = {},
            ruleHint = {
                RuleHint(
                    groupEnding = "-ar",
                    rule = "Most en-words ending in unstressed *-el* take *-ar*",
                    reliability = "fits mostly",
                    onClick = {},
                    details = "The e drops: nyck*el* → nyckl*ar*. Also: en cykel, en fågel",
                )
            },
        )
    }
}
