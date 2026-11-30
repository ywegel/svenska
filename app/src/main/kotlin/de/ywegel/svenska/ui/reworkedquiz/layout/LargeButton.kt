package de.ywegel.svenska.ui.reworkedquiz.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** The one main step of a quiz screen, larger than a normal button so it is easy to hit card after card. */
@Composable
fun LargeButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, trailingIcon: ImageVector? = null) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        contentPadding = PaddingValues(horizontal = Spacings.xxl),
    ) {
        Text(text, style = SvenskaTheme.typography.titleMedium)
        trailingIcon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                modifier = Modifier.padding(start = Spacings.xs).size(18.dp),
            )
        }
    }
}

@Preview
@Composable
private fun LargeButtonPreview() {
    SvenskaTheme {
        LargeButton(text = "Continue", onClick = {})
    }
}
