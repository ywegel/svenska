package de.ywegel.svenska.ui.reworkedquiz.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** The large card of the quiz, behind a prompt as well as behind the numbers of a session. */
@Composable
fun QuizCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(Spacings.xl),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Spacings.l),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = SvenskaTheme.shapes.extraLarge,
        color = SvenskaTheme.colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}

@Preview
@Composable
private fun QuizCardPreview() {
    SvenskaTheme {
        QuizCard {
            Text("21 right")
            Text("4 to repeat")
        }
    }
}
