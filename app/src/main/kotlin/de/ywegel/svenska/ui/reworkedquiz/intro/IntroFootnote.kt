package de.ywegel.svenska.ui.reworkedquiz.intro

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaTheme

/** A short line under the card of an intro that says what happens next. */
@Composable
internal fun IntroFootnote(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacings.m),
        style = SvenskaTheme.typography.bodyMedium,
        color = SvenskaTheme.colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
