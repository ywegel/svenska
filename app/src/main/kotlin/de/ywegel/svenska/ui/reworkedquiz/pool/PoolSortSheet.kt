package de.ywegel.svenska.ui.reworkedquiz.pool

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** Default: the oldest queued word first. Ties within a status are sorted by queue time. */
data class PoolSort(val key: PoolSortKey = PoolSortKey.QUEUE_TIME, val reversed: Boolean = false)

enum class PoolSortKey(
    @StringRes val label: Int,
    @StringRes val order: Int,
    @StringRes val reversedOrder: Int,
) {
    QUEUE_TIME(
        label = R.string.reworkedQuiz_pool_sort_queue_time,
        order = R.string.reworkedQuiz_pool_sort_oldest_first,
        reversedOrder = R.string.reworkedQuiz_pool_sort_newest_first,
    ),
    STATUS(
        label = R.string.reworkedQuiz_pool_sort_status,
        order = R.string.reworkedQuiz_pool_sort_status_order,
        reversedOrder = R.string.reworkedQuiz_pool_sort_status_order_reversed,
    ),
}

/** Tapping the selected key again reverses it, so the sheet has no own entry for the direction. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoolSortSheet(sort: PoolSort, onSortKeyClick: (PoolSortKey) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        PoolSortContent(sort = sort, onSortKeyClick = onSortKeyClick)
    }
}

@Composable
private fun PoolSortContent(sort: PoolSort, onSortKeyClick: (PoolSortKey) -> Unit) {
    Column(
        modifier = Modifier.padding(start = Spacings.m, end = Spacings.m, bottom = Spacings.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacings.xxs),
    ) {
        Text(
            text = stringResource(R.string.reworkedQuiz_pool_sort_title),
            style = SvenskaTheme.typography.titleLarge,
            modifier = Modifier.padding(start = Spacings.m, bottom = Spacings.s),
        )
        for (key in PoolSortKey.entries) {
            SortKeyItem(
                key = key,
                selected = key == sort.key,
                reversed = sort.reversed,
                onClick = { onSortKeyClick(key) },
            )
        }
    }
}

@Composable
private fun SortKeyItem(key: PoolSortKey, selected: Boolean, reversed: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(key.label)) },
        supportingContent = { Text(stringResource(if (selected && reversed) key.reversedOrder else key.order)) },
        leadingContent = {
            if (selected) {
                Icon(
                    imageVector = if (reversed) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = stringResource(
                        if (reversed) {
                            R.string.reworkedQuiz_pool_sort_descending
                        } else {
                            R.string.reworkedQuiz_pool_sort_ascending
                        },
                    ),
                )
            } else {
                // Keeps the labels of both entries aligned
                Spacer(Modifier.size(ICON_SIZE))
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = if (selected) SvenskaTheme.colors.secondaryContainer else Color.Transparent,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(Spacings.m))
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick),
    )
}

private val ICON_SIZE = 24.dp

// The sheet itself doesn't render in previews, so this shows its content
@Preview(showBackground = true)
@Composable
private fun PoolSortContentPreview() {
    SvenskaTheme {
        PoolSortContent(sort = PoolSort(), onSortKeyClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun PoolSortContentReversedStatusPreview() {
    SvenskaTheme {
        PoolSortContent(sort = PoolSort(key = PoolSortKey.STATUS, reversed = true), onSortKeyClick = {})
    }
}
