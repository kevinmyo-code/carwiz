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
import kotlin.time.Duration
import kotlinx.coroutines.delay

@Composable
fun Toast(text: String, key: Any, shownFor: Duration, onGone: () -> Unit, modifier: Modifier = Modifier) {
    val gone by rememberUpdatedState(onGone)
    val rise = LocalToastRise.current
    LaunchedEffect(key) {
        delay(shownFor + rise)
        gone()
    }
    Text(
        text,
        modifier = modifier
            .toastPlace()
            .padding(horizontal = OttoSpace.block, vertical = OttoSpace.gutter)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = OttoTheme.type.strong,
        color = OttoTheme.colors.onInk,
        textAlign = TextAlign.Center,
    )
}

@Composable
fun Modifier.toastPlace(): Modifier = fillMaxWidth()
    .padding(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section)
    .background(OttoTheme.colors.ink, OttoTheme.shapes.tile)
