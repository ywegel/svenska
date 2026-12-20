package de.ywegel.svenska.ui.reworkedquiz.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme
import kotlin.math.roundToInt

private const val NEW_PER_DAY_MAX = 30
private const val BACKLOG_LIMIT_MIN = 20
private const val BACKLOG_LIMIT_MAX = 300
private const val BACKLOG_LIMIT_STEP = 10

/**
 * The two limits that decide how many new cards a day brings.
 *
 * @property newPerDay How many new cards a day brings at most. New words and new forms share it.
 * @property backlogLimit With more reviews due than this, a day brings no new words.
 */
data class NewCardLimits(val newPerDay: Int, val backlogLimit: Int)

/** Changes the [NewCardLimits]. Every change applies right away, done only closes the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSettingsSheet(limits: NewCardLimits, onLimitsChange: (NewCardLimits) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        QuizSettingsContent(limits = limits, onLimitsChange = onLimitsChange, onDone = onDismiss)
    }
}

@Composable
private fun QuizSettingsContent(limits: NewCardLimits, onLimitsChange: (NewCardLimits) -> Unit, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacings.xl, end = Spacings.xl, bottom = Spacings.xl),
        verticalArrangement = Arrangement.spacedBy(Spacings.l),
    ) {
        Text(stringResource(R.string.reworkedQuiz_settings_title), style = SvenskaTheme.typography.titleLarge)
        LimitSlider(
            label = stringResource(R.string.reworkedQuiz_settings_new_per_day),
            description = stringResource(R.string.reworkedQuiz_settings_new_per_day_description),
            value = limits.newPerDay,
            range = 0..NEW_PER_DAY_MAX,
            step = 1,
            onValueChange = { onLimitsChange(limits.copy(newPerDay = it)) },
        )
        HorizontalDivider(color = SvenskaTheme.colors.outlineVariant)
        LimitSlider(
            label = stringResource(R.string.reworkedQuiz_settings_backlog_limit),
            description = stringResource(R.string.reworkedQuiz_settings_backlog_limit_description),
            value = limits.backlogLimit,
            range = BACKLOG_LIMIT_MIN..BACKLOG_LIMIT_MAX,
            step = BACKLOG_LIMIT_STEP,
            onValueChange = { onLimitsChange(limits.copy(backlogLimit = it)) },
        )
        Button(onClick = onDone, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.reworkedQuiz_action_done))
        }
    }
}

@Suppress("detekt:LongParameterList")
@Composable
private fun LimitSlider(
    label: String,
    description: String,
    value: Int,
    range: IntRange,
    step: Int,
    onValueChange: (Int) -> Unit,
) {
    val sliderState = rememberSliderState(
        value = value.toFloat(),
        steps = (range.last - range.first) / step - 1,
        trackRange = range.first.toFloat()..range.last.toFloat(),
    )

    LaunchedEffect(value) {
        if (!sliderState.isDragging && sliderState.value.roundToInt() != value) {
            sliderState.value = value.toFloat()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacings.xxs)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f), style = SvenskaTheme.typography.bodyLarge)
            Text(
                text = sliderState.value.roundToInt().toString(),
                style = SvenskaTheme.typography.titleMedium,
                color = SvenskaTheme.colors.primary,
            )
        }
        Slider(
            state = sliderState,
            onValueChange = { sliderState.value = it },
            modifier = Modifier.semantics { contentDescription = label },
            onValueChangeFinished = { onValueChange(sliderState.value.roundToInt()) },
            // With up to 30 stops, the tick marks would only be noise. The number above shows the value.
            colors = SliderDefaults.colors(activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent),
        )
        Text(description, style = SvenskaTheme.typography.bodyMedium, color = SvenskaTheme.colors.onSurfaceVariant)
    }
}

// The sheet itself doesn't render in previews, so this shows its content
@Preview(showBackground = true)
@Composable
private fun QuizSettingsContentPreview() {
    SvenskaTheme {
        QuizSettingsContent(
            limits = NewCardLimits(newPerDay = 10, backlogLimit = 100),
            onLimitsChange = {},
            onDone = {},
        )
    }
}
