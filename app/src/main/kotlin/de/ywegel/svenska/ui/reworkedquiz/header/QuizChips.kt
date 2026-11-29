package de.ywegel.svenska.ui.reworkedquiz.header

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.ui.common.vocabulary.mainGroupUserFacingString
import de.ywegel.svenska.ui.common.vocabulary.subGroupAbbreviation
import de.ywegel.svenska.ui.reworkedquiz.theme.groupEndingColor
import de.ywegel.svenska.ui.reworkedquiz.theme.ratingColors
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme
import one.felsen.fsrskt.fsrs6.FsrsRating

/** The row of chips under the top bar that says what the card asks. */
@Composable
fun QuizChipRow(modifier: Modifier = Modifier, chips: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = modifier.padding(horizontal = Spacings.m),
        horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
        verticalArrangement = Arrangement.spacedBy(Spacings.xs),
        // A clickable chip is taller for its touch target, the labels stay centered next to it
        itemVerticalAlignment = Alignment.CenterVertically,
        content = chips,
    )
}

/** What is asked, e.g. "DE → SV · Forms" when the forms are asked along. */
@Composable
fun FacetChip(facets: List<QuizFacet>) {
    val text = facets.map { it.label() }.joinToString(" · ")
    QuizLabel(borderColor = SvenskaTheme.colors.outlineVariant) {
        Text(text, color = SvenskaTheme.colors.onSurfaceVariant)
    }
}

/**
 * The word type, and with [revealSubgroup] also its group. The group is only revealed after the answer, as it would
 * give the forms away.
 */
@Composable
fun WordGroupChip(wordGroup: WordGroup, revealSubgroup: Boolean) {
    // TODO: Show the group as its lowercase ending ("-ar" instead of "Ar"), once WordGroup has such abbreviations
    val subgroup = wordGroup.subGroupAbbreviation()?.takeUnless { wordGroup.isSubgroupUndefined }
    if (revealSubgroup && subgroup != null) {
        val endingColor = groupEndingColor
        QuizLabel(containerColor = SvenskaTheme.colors.tertiaryContainer) {
            Text(
                text = buildAnnotatedString {
                    append(wordGroup.mainGroupUserFacingString())
                    append(" ")
                    withStyle(SpanStyle(color = endingColor, fontWeight = FontWeight.Bold)) { append(subgroup) }
                },
                color = SvenskaTheme.colors.onTertiaryContainer,
            )
        }
    } else {
        QuizLabel(borderColor = SvenskaTheme.colors.outlineVariant) {
            Text(wordGroup.mainGroupUserFacingString(), color = SvenskaTheme.colors.onSurfaceVariant)
        }
    }
}

enum class NewCardKind { WORD, FORMS }

/** Marks an intro card and how much of today's new card limit it uses. */
@Composable
fun NewCardChip(kind: NewCardKind, numberToday: Int, dailyLimit: Int) {
    val label = when (kind) {
        NewCardKind.WORD -> R.string.reworkedQuiz_new_word
        NewCardKind.FORMS -> R.string.reworkedQuiz_new_forms
    }
    QuizLabel(borderColor = SvenskaTheme.colors.primary) {
        Text(stringResource(label, numberToday, dailyLimit), color = SvenskaTheme.colors.primary)
    }
}

/** The forms of this word look wrong, so its forms card waits. Tapping explains why. */
@Composable
fun FormsNeedReviewChip(onClick: () -> Unit) {
    val colors = ratingColors(FsrsRating.HARD)
    val description = stringResource(R.string.reworkedQuiz_forms_need_review_description)
    AssistChip(
        onClick = onClick,
        label = { Text(stringResource(R.string.reworkedQuiz_forms_need_review)) },
        modifier = Modifier.semantics { contentDescription = description },
        leadingIcon = {
            Icon(
                imageVector = SvenskaIcons.WarningAmber,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = colors.container,
            labelColor = colors.content,
            leadingIconContentColor = colors.content,
        ),
        border = null,
    )
}

/** Looks like a chip, but only labels something, so it is not clickable. */
@Composable
fun QuizLabel(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.heightIn(min = 32.dp),
        shape = SvenskaTheme.shapes.small,
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = Spacings.s, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            ProvideTextStyle(SvenskaTheme.typography.labelLarge, content)
        }
    }
}

@Composable
private fun QuizFacet.label(): String = stringResource(
    when (this) {
        QuizFacet.SV_DE -> R.string.reworkedQuiz_facet_sv_de
        QuizFacet.DE_SV -> R.string.reworkedQuiz_facet_de_sv
        QuizFacet.FORMS -> R.string.reworkedQuiz_facet_forms
    },
)

// The undefined abbreviation is "?", which tells nothing in a chip
private val WordGroup.isSubgroupUndefined: Boolean
    get() = (this as? WordGroup.Noun)?.subgroup == WordGroup.NounSubgroup.UNDEFINED ||
        (this as? WordGroup.Verb)?.subgroup == WordGroup.VerbSubgroup.UNDEFINED

@Preview
@Composable
private fun QuizChipRowPreview() {
    SvenskaTheme {
        QuizChipRow {
            FacetChip(listOf(QuizFacet.DE_SV, QuizFacet.FORMS))
            WordGroupChip(WordGroup.Noun(WordGroup.NounSubgroup.AR), revealSubgroup = true)
            NewCardChip(NewCardKind.WORD, numberToday = 3, dailyLimit = 10)
            FormsNeedReviewChip(onClick = {})
        }
    }
}
