package de.ywegel.svenska.ui.reworkedquiz.pool

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.quiz.QuizPoolStatus
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** The status chips in one row, below them the forms chip with the number of words whose forms need review. */
@Composable
fun PoolFilterChips(
    filter: PoolFilter,
    formsNeedReviewCount: Int,
    onToggleStatus: (QuizPoolStatus) -> Unit,
    onToggleCheckForms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(horizontal = Spacings.m)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacings.xs)) {
            for (status in STATUS_CHIP_ORDER) {
                val selected = status in filter.statuses
                FilterChip(
                    selected = selected,
                    onClick = { onToggleStatus(status) },
                    label = { Text(stringResource(status.label)) },
                    leadingIcon = if (selected) {
                        { ChipIcon(Icons.Rounded.Check) }
                    } else {
                        null
                    },
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacings.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckFormsChip(
                selected = filter.checkForms,
                // A selected chip stays enabled, else it could not be deselected at zero words.
                enabled = formsNeedReviewCount > 0 || filter.checkForms,
                onClick = onToggleCheckForms,
            )
            Text(
                text = if (formsNeedReviewCount == 0) {
                    stringResource(R.string.reworkedQuiz_pool_nothing_to_check)
                } else {
                    pluralStringResource(
                        R.plurals.reworkedQuiz_pool_forms_count,
                        formsNeedReviewCount,
                        formsNeedReviewCount,
                    )
                },
                style = SvenskaTheme.typography.bodyMedium,
                color = SvenskaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

/** In error colors, as these words need the user to fix something, unlike the status chips that only filter. */
@Composable
private fun CheckFormsChip(selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = SvenskaTheme.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(stringResource(R.string.reworkedQuiz_pool_check_forms)) },
        leadingIcon = { ChipIcon(if (selected) Icons.Rounded.Check else Icons.Rounded.Warning) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.errorContainer,
            labelColor = colors.onErrorContainer,
            iconColor = colors.onErrorContainer,
            selectedContainerColor = colors.error,
            selectedLabelColor = colors.onError,
            selectedLeadingIconColor = colors.onError,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = colors.errorContainer,
        ),
    )
}

@Composable
private fun ChipIcon(icon: ImageVector) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
}

private val STATUS_CHIP_ORDER = listOf(QuizPoolStatus.QUEUED, QuizPoolStatus.ACTIVE, QuizPoolStatus.PAUSED)

@get:StringRes
private val QuizPoolStatus.label: Int
    get() = when (this) {
        QuizPoolStatus.QUEUED -> R.string.reworkedQuiz_pool_status_waiting
        QuizPoolStatus.ACTIVE -> R.string.reworkedQuiz_pool_status_active
        QuizPoolStatus.PAUSED -> R.string.reworkedQuiz_pool_status_paused
    }

@Preview(showBackground = true)
@Composable
private fun PoolFilterChipsPreview() {
    SvenskaTheme {
        PoolFilterChips(
            filter = PoolFilter(statuses = setOf(QuizPoolStatus.ACTIVE)),
            formsNeedReviewCount = 4,
            onToggleStatus = {},
            onToggleCheckForms = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PoolFilterChipsCheckFormsPreview() {
    SvenskaTheme {
        PoolFilterChips(
            filter = PoolFilter(checkForms = true),
            formsNeedReviewCount = 1,
            onToggleStatus = {},
            onToggleCheckForms = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PoolFilterChipsNothingToCheckPreview() {
    SvenskaTheme {
        PoolFilterChips(
            filter = PoolFilter(),
            formsNeedReviewCount = 0,
            onToggleStatus = {},
            onToggleCheckForms = {},
        )
    }
}
