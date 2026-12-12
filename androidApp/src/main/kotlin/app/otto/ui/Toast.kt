package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlinx.coroutines.delay

private const val SHOWN_MS = 2_600L

@Composable
fun Toast(text: String, onGone: () -> Unit, modifier: Modifier = Modifier) {
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(text) {
        delay(SHOWN_MS)
        gone()
    }
    Text(
        text,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = OttoSpace.gutter, end = OttoSpace.gutter, bottom = OttoSpace.section)
            .background(OttoTheme.colors.ink, OttoTheme.shapes.button)
            .padding(OttoSpace.gutter)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = OttoTheme.type.strong,
        color = OttoTheme.colors.onInk,
        textAlign = TextAlign.Center,
    )
}
