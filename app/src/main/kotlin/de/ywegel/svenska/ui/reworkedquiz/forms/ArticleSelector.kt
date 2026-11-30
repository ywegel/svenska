package de.ywegel.svenska.ui.reworkedquiz.forms

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.ui.common.vocabulary.article
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * en / ett for the forms card. The segments never take focus, so tapping one keeps the keyboard open on the plural
 * field.
 *
 * @param selected `null` until the user picks one.
 */
@Composable
fun ArticleSelector(selected: Gender?, onSelect: (Gender) -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.reworkedQuiz_article)
    SingleChoiceSegmentedButtonRow(modifier = modifier.semantics { contentDescription = description }) {
        Gender.entries.forEachIndexed { index, gender ->
            SegmentedButton(
                selected = gender == selected,
                onClick = { onSelect(gender) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = Gender.entries.size),
                modifier = Modifier
                    // As tall as the plural field next to or below it
                    .heightIn(min = OutlinedTextFieldDefaults.MinHeight)
                    .focusProperties { canFocus = false },
                // The fill shows the choice. A check mark would widen the segment and push the field next to it.
                icon = {},
                label = { Text(gender.article(), style = SvenskaTheme.typography.titleMedium) },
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
