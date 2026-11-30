package de.ywegel.svenska.ui.reworkedquiz.forms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.common.vocabulary.stringWithHighlightSeparators
import de.ywegel.svenska.ui.reworkedquiz.theme.groupEndingColor
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * The rule that suggests the word group, after the forms are answered or introduced. Only a hint: the group never
 * depends on it. Tapping opens the explanation of the word group.
 *
 * @param groupEnding The group as its ending, e.g. "-ar". `null` leaves it out, for when the hint has to stay short.
 * @param rule Text with the endings between stars, which are shown in the group color: "Unstressed *-el* → *-ar*".
 * @param reliability How often the rule holds, e.g. "fits mostly". `null` leaves it out like [groupEnding].
 * @param details Examples and exceptions with the same star syntax, `null` to keep the hint to one line.
 */
@Composable
fun RuleHint(
    groupEnding: String?,
    rule: String,
    reliability: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    details: String? = null,
) {
    val endingStyle = SpanStyle(color = groupEndingColor, fontWeight = FontWeight.Bold)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.reworkedQuiz_rule_details),
                onClick = onClick,
            )
            .padding(vertical = Spacings.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacings.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        groupEnding?.let {
            Text(
                text = it,
                modifier = Modifier
                    .background(SvenskaTheme.colors.tertiaryContainer, SvenskaTheme.shapes.small)
                    .padding(horizontal = Spacings.xs, vertical = Spacings.xxxs),
                style = SvenskaTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = SvenskaTheme.colors.onTertiaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacings.xxs)) {
            Text(
                text = stringWithHighlightSeparators(listOfNotNull(rule, reliability).joinToString(" · "), endingStyle),
                style = SvenskaTheme.typography.bodyMedium,
            )
            details?.let {
                Text(
                    text = stringWithHighlightSeparators(it, endingStyle),
                    style = SvenskaTheme.typography.bodyMedium,
                    color = SvenskaTheme.colors.onSurfaceVariant,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = SvenskaTheme.colors.onSurfaceVariant,
        )
    }
}

/** The texts of a [RuleHint], for screens that show it shorter or longer depending on the room they have. */
data class GroupRule(val groupEnding: String, val rule: String, val reliability: String, val details: String?)

@Preview
@Composable
private fun RuleHintPreview() {
    SvenskaTheme {
        RuleHint(
            groupEnding = "-ar",
            rule = "Unstressed *-el* → *-ar*",
            reliability = "fits mostly",
            onClick = {},
            details = "The e drops: nyck*el* → nyckl*ar*. Also: en cykel, en fågel",
        )
    }
}
