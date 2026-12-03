package de.ywegel.svenska.ui.reworkedquiz.question

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerField
import de.ywegel.svenska.ui.reworkedquiz.answer.AnswerFieldState
import de.ywegel.svenska.ui.reworkedquiz.answer.AnsweredTranslationRow
import de.ywegel.svenska.ui.reworkedquiz.forms.GroupRule
import de.ywegel.svenska.ui.reworkedquiz.forms.RuleHint
import de.ywegel.svenska.ui.reworkedquiz.forms.VocabularyFormsGrid
import de.ywegel.svenska.ui.reworkedquiz.forms.VocabularyFormsLine
import de.ywegel.svenska.ui.reworkedquiz.header.FacetChip
import de.ywegel.svenska.ui.reworkedquiz.header.QuizChipRow
import de.ywegel.svenska.ui.reworkedquiz.header.QuizLabel
import de.ywegel.svenska.ui.reworkedquiz.header.QuizTopBar
import de.ywegel.svenska.ui.reworkedquiz.header.WordGroupChip
import de.ywegel.svenska.ui.reworkedquiz.layout.AdaptiveContent
import de.ywegel.svenska.ui.reworkedquiz.layout.HeightTier
import de.ywegel.svenska.ui.reworkedquiz.layout.PrimaryQuizAction
import de.ywegel.svenska.ui.reworkedquiz.layout.PromptCard
import de.ywegel.svenska.ui.reworkedquiz.layout.QuizPageLayout
import de.ywegel.svenska.ui.reworkedquiz.layout.ResultActionBar
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/**
 * The answer of a forms card in the field it was typed into, so the keyboard stays open for the next card. Above it all
 * forms with their changing parts in the group color and the rule of the group, which take more room the more there is.
 *
 * @param answeredTranslation The [AnsweredTranslationRow] with its rating when the translation was asked before,
 * `null` if only the forms were asked.
 * @param answer All typed forms in one line, e.g. "en · nycklar".
 * @param result The rating the forms get on [onNext], an override already applied.
 * @param availableOverride The override the forms offer, `null` if there is none or they are already overridden.
 * @param rule The rule of the word's group, `null` if no rule fits it.
 * @param nextReviews When the word comes again, only shown when there is room for it.
 */
@Suppress("detekt:LongParameterList")
@Composable
fun FormsResultScreen(
    vocabulary: Vocabulary,
    answeredTranslation: (@Composable () -> Unit)?,
    answer: String,
    result: AnswerFieldState.Answered,
    isOverridden: Boolean,
    availableOverride: RatingOverride?,
    rule: GroupRule?,
    onRuleClick: () -> Unit,
    nextReviews: NextReviews?,
    onNext: () -> Unit,
    onOverride: (RatingOverride) -> Unit,
    onUndoOverride: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    snackbarHost: @Composable () -> Unit = {},
    topBar: @Composable () -> Unit,
) {
    val facets = listOfNotNull(QuizFacet.DE_SV.takeIf { answeredTranslation != null }, QuizFacet.FORMS)

    QuizPageLayout(
        topBar = topBar,
        chips = {
            QuizChipRow {
                FacetChip(facets)
                WordGroupChip(vocabulary.wordGroup, revealSubgroup = true)
            }
        },
        actionBar = { ResultActionBar(availableOverride, isOverridden, onNext, onOverride, onUndoOverride) },
        modifier = modifier,
        snackbarHost = snackbarHost,
    ) {
        AdaptiveContent(
            compact = FormsResultLayout.LINE,
            tiers = formsResultTiers(
                hasTranslationRow = answeredTranslation != null,
                hasRule = rule != null,
                hasNextReviews = nextReviews != null,
            ),
        ) { layout ->
            FormsResultContent(
                layout = layout,
                vocabulary = vocabulary,
                answeredTranslation = answeredTranslation,
                answer = answer,
                result = result,
                rule = rule,
                onRuleClick = onRuleClick,
                nextReviews = nextReviews,
                onNext = onNext,
                focusRequester = focusRequester,
            )
        }
    }
}

/** When the forms and the translation of the word are due again, counted from now. */
data class NextReviews(val formsIn: Duration, val translationIn: Duration?)

private enum class FormsResultLayout {
    /** The forms in one line and the rule in short, for when the keyboard leaves little room. */
    LINE,

    /** The forms one by one with their names on a card, with the rule. */
    CARD,

    /** Like [CARD] with larger forms, the rule explained and when the word comes again. */
    TALL,
}

// Measured where the card stops scrolling, as a base plus what the translation row, the rule and the next reviews add.
// Fixed: card paddings, divider, gaps and the field. Text: the forms, rule, field and translation row.
private fun formsResultTiers(
    hasTranslationRow: Boolean,
    hasRule: Boolean,
    hasNextReviews: Boolean,
): List<HeightTier<FormsResultLayout>> {
    fun tier(layout: FormsResultLayout, base: TierHeight, rule: TierHeight, nextReviews: TierHeight = TierHeight.ZERO) =
        listOfNotNull(
            base,
            TRANSLATION_ROW_HEIGHT.takeIf { hasTranslationRow },
            rule.takeIf { hasRule },
            nextReviews.takeIf { hasNextReviews },
        ).reduce(TierHeight::plus).let { HeightTier(layout, it.fixed, it.text) }

    return listOf(
        // The rule stays one line on the card, so it is as high as its touch target with any font
        tier(FormsResultLayout.CARD, base = TierHeight(126.dp, 90.dp), rule = TierHeight(60.dp, 0.dp)),
        tier(
            FormsResultLayout.TALL,
            base = TierHeight(150.dp, 90.dp),
            // The explanation wraps into more lines with a larger font, so it grows faster than the font scale
            rule = TierHeight(0.dp - 50.dp, 183.dp),
            nextReviews = TierHeight(37.dp, 47.dp),
        ),
    )
}

private data class TierHeight(val fixed: Dp, val text: Dp) {
    operator fun plus(other: TierHeight) = TierHeight(fixed + other.fixed, text + other.text)

    companion object {
        val ZERO = TierHeight(0.dp, 0.dp)
    }
}

private val TRANSLATION_ROW_HEIGHT = TierHeight(44.dp, 20.dp)

@Suppress("detekt:LongParameterList")
@Composable
private fun FormsResultContent(
    layout: FormsResultLayout,
    vocabulary: Vocabulary,
    answer: String,
    result: AnswerFieldState.Answered,
    rule: GroupRule?,
    onRuleClick: () -> Unit,
    nextReviews: NextReviews?,
    onNext: () -> Unit,
    focusRequester: FocusRequester,
    answeredTranslation: (@Composable () -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacings.m)) {
        answeredTranslation?.invoke()
        when (layout) {
            FormsResultLayout.LINE -> {
                VocabularyFormsLine(vocabulary, textStyle = SvenskaTheme.typography.titleMedium)
                rule?.let {
                    RuleHint(
                        groupEnding = null,
                        rule = it.rule,
                        reliability = null,
                        onClick = onRuleClick,
                    )
                }
                Spacer(Modifier.weight(1f))
            }

            FormsResultLayout.CARD, FormsResultLayout.TALL -> FormsCard(
                vocabulary = vocabulary,
                rule = rule,
                onRuleClick = onRuleClick,
                nextReviews = nextReviews.takeIf { layout == FormsResultLayout.TALL },
                isTall = layout == FormsResultLayout.TALL,
                modifier = Modifier.weight(1f),
            )
        }
        AnswerField(
            value = answer,
            onValueChange = {},
            label = answerLabel(vocabulary.wordGroup),
            state = result,
            imeAction = PrimaryQuizAction.NEXT.imeAction,
            onImeAction = onNext,
            focusRequester = focusRequester,
        )
    }
}

@Suppress("detekt:LongParameterList")
@Composable
private fun FormsCard(
    vocabulary: Vocabulary,
    rule: GroupRule?,
    onRuleClick: () -> Unit,
    nextReviews: NextReviews?,
    isTall: Boolean,
    modifier: Modifier,
) {
    PromptCard(
        framed = true,
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
        // The card shares the room above the keyboard with the translation row and the answer
        cardPadding = if (isTall) Spacings.xl else Spacings.l,
    ) {
        VocabularyFormsGrid(
            vocabulary = vocabulary,
            textStyle = if (isTall) SvenskaTheme.typography.headlineSmall else SvenskaTheme.typography.titleLarge,
            rowSpacing = if (isTall) Spacings.m else Spacings.xs,
        )
        rule?.let {
            // The gap alone sets the rule apart where the card is tight
            if (isTall) HorizontalDivider(modifier = Modifier.padding(vertical = Spacings.xxs))
            RuleHint(
                groupEnding = it.groupEnding,
                rule = it.rule,
                // Keeps the rule to one line. Tapping it explains the group, how reliable the rule is too
                reliability = it.reliability.takeIf { isTall },
                onClick = onRuleClick,
                details = it.details.takeIf { isTall },
            )
        }
        nextReviews?.let { NextReviewLabels(it) }
    }
}

@Composable
private fun NextReviewLabels(nextReviews: NextReviews) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
        verticalArrangement = Arrangement.spacedBy(Spacings.xs),
    ) {
        NextReviewLabel(stringResource(R.string.reworkedQuiz_next_forms, nextReviews.formsIn.dueText()))
        nextReviews.translationIn?.let {
            NextReviewLabel(stringResource(R.string.reworkedQuiz_next_translation, it.dueText()))
        }
    }
}

@Composable
private fun NextReviewLabel(text: String) {
    QuizLabel(borderColor = SvenskaTheme.colors.outlineVariant) {
        Text(text, color = SvenskaTheme.colors.onSurfaceVariant)
    }
}

@Composable
private fun Duration.dueText(): String {
    val days = inWholeDays.toInt()
    return if (days == 0) {
        stringResource(R.string.reworkedQuiz_due_later_today)
    } else {
        pluralStringResource(R.plurals.reworkedQuiz_due_in_days, days, days)
    }
}

/** The names of the typed forms, in the order of the answer: "Article · Plural". */
@Composable
private fun answerLabel(wordGroup: WordGroup): String = when (wordGroup) {
    is WordGroup.Noun -> listOf(R.string.reworkedQuiz_article, R.string.addEdit_form_noun_plural)
    is WordGroup.Verb -> listOf(R.string.addEdit_form_verb_past, R.string.addEdit_form_verb_supine)
    WordGroup.Adjective -> listOf(R.string.addEdit_form_adjective_neuter, R.string.addEdit_form_adjective_plural)
    WordGroup.Other -> emptyList()
}.map { stringResource(it) }.joinToString(" · ")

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

private val previewRule = GroupRule(
    groupEnding = "-ar",
    rule = "Unstressed *-el* → *-ar*",
    reliability = "fits mostly",
    details = "The e drops: nyck*el* → nyckl*ar*. Also: en cykel, en fågel",
)

// Top bar, chips and action bar take 172 dp, 179 dp at font scale 1.3. So the content is 300, 344 and 525 dp: below
// the card tier at 340 dp, above it and above the tall tier at 521 dp. With the larger font 380 dp, above its 373 dp.
@Preview(widthDp = 360, heightDp = 472)
@Preview(widthDp = 360, heightDp = 516)
@Preview(widthDp = 360, heightDp = 697)
@Preview(widthDp = 360, heightDp = 559, fontScale = 1.3f)
@Composable
private fun FormsResultAfterWrongTranslationPreview() {
    SvenskaTheme {
        FormsResultScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = previewNoun,
            answeredTranslation = {
                AnsweredTranslationRow(
                    prompt = previewNoun.translation,
                    wrongAnswer = null,
                    expected = previewNoun.word,
                    rating = FsrsRating.AGAIN,
                    onActuallyCorrect = null,
                )
            },
            answer = "en · nycklar",
            result = AnswerFieldState.Answered(FsrsRating.GOOD, note = null, marks = null),
            isOverridden = false,
            availableOverride = RatingOverride.EASY,
            rule = previewRule,
            onRuleClick = {},
            nextReviews = NextReviews(formsIn = 4.days, translationIn = 1.days),
            onNext = {},
            onOverride = {},
            onUndoOverride = {},
        ) {
            QuizTopBar(answeredCount = 15, remainingCount = 23, onClose = {}, onEditWord = {})
        }
    }
}

// The content is 280 dp, just above the card tier at 276 dp without the translation row
@Preview(widthDp = 360, heightDp = 452)
@Composable
private fun VerbFormsResultPreview() {
    SvenskaTheme {
        FormsResultScreen(
            focusRequester = remember { FocusRequester() },
            vocabulary = Vocabulary(
                word = "skriva",
                wordSuffix = "om",
                translation = "umschreiben",
                wordGroup = WordGroup.Verb(WordGroup.VerbSubgroup.GROUP_4_SPECIAL),
                form1 = "skriver",
                form2 = "skrev",
                form3 = "skrivit",
                containerId = 0,
            ),
            answeredTranslation = null,
            answer = "skrev · skrivit",
            result = AnswerFieldState.Answered(FsrsRating.GOOD, note = null, marks = null),
            isOverridden = false,
            availableOverride = RatingOverride.EASY,
            rule = GroupRule(
                groupEnding = "4",
                rule = "Strong verb: the vowel changes, *i* → *e*",
                reliability = "learn by heart",
                details = null,
            ),
            onRuleClick = {},
            nextReviews = null,
            onNext = {},
            onOverride = {},
            onUndoOverride = {},
        ) {
            QuizTopBar(answeredCount = 18, remainingCount = 20, onClose = {}, onEditWord = {})
        }
    }
}
