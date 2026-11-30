package de.ywegel.svenska.ui.reworkedquiz.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/**
 * Holds what is asked and answered. [framed] shows it vertically centered on a [QuizCard], for when the content area
 * has room for it. Unframed, the content starts at the top without a card, for short content areas.
 *
 * Scrolls if the content doesn't fit, e.g. with a large font scale.
 *
 * @param horizontalAlignment Of the content on the card. Unframed, the content always starts at the start edge.
 * @param cardPadding Around the content on the card, smaller for content that needs the room.
 */
@Composable
fun PromptCard(
    framed: Boolean,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    cardPadding: Dp = Spacings.xl,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (framed) {
        QuizCard(modifier = modifier, contentPadding = PaddingValues()) {
            ScrollingPrompt(
                padding = cardPadding,
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = horizontalAlignment,
                modifier = Modifier.weight(1f),
                content = content,
            )
        }
    } else {
        ScrollingPrompt(
            padding = 0.dp,
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start,
            modifier = modifier,
            content = content,
        )
    }
}

@Composable
private fun ScrollingPrompt(
    padding: Dp,
    verticalAlignment: Alignment.Vertical,
    horizontalAlignment: Alignment.Horizontal,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // Without a minimum height, the scrolling column could not center its content
                .heightIn(min = maxHeight)
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(space = Spacings.s, alignment = verticalAlignment),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/** Names the language of what follows on a [PromptCard], e.g. "Swedish". */
@Composable
fun PromptLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = SvenskaTheme.typography.labelMedium,
        color = SvenskaTheme.colors.onSurfaceVariant,
    )
}

@Preview(heightDp = 300)
@Composable
private fun FramedPromptCardPreview() {
    SvenskaTheme {
        PromptCard(framed = true) {
            PromptLabel("Swedish")
            Text("vägg", style = SvenskaTheme.typography.displayMedium)
        }
    }
}
