package de.ywegel.svenska.ui.reworkedquiz.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.ui.common.vocabulary.article
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * en / ett for the forms card. The chips never take focus, so tapping one keeps the keyboard open on the plural field.
 *
 * @param selected `null` until the user picks one.
 */
@Composable
fun ArticleSelector(selected: Gender?, onSelect: (Gender) -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.reworkedQuiz_article)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
    ) {
        Gender.entries.forEach { gender ->
            val isSelected = gender == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(gender) },
                label = { Text(gender.article(), style = SvenskaTheme.typography.titleMedium) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .focusProperties { canFocus = false },
                leadingIcon = if (isSelected) {
                    { Icon(SvenskaIcons.Check, null, Modifier.heightIn(max = FilterChipDefaults.IconSize)) }
                } else {
                    null
                },
            )
        }
    }
}

@Preview
@Composable
private fun ArticleSelectorPreview() {
    SvenskaTheme {
        ArticleSelector(selected = Gender.Ultra, onSelect = {})
    }
}
