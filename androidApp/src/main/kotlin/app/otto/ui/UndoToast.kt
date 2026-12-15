package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.time.Duration
import kotlinx.coroutines.delay

@Composable
fun UndoToast(text: String, action: String, key: Any, shownFor: Duration, onUndo: () -> Unit, onGone: () -> Unit, modifier: Modifier = Modifier) {
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(key) {
        delay(shownFor)
        gone()
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = OttoSpace.gutter, end = OttoSpace.gutter, bottom = OttoSpace.section)
            .background(OttoTheme.colors.ink, OttoTheme.shapes.button)
            .padding(start = OttoSpace.gutter, end = OttoSpace.near)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f).padding(vertical = OttoSpace.gutter), style = OttoTheme.type.strong, color = OttoTheme.colors.onInk)
        TextButton(
            onClick = onUndo,
            modifier = Modifier.heightIn(min = OttoSize.touch),
            shape = OttoTheme.shapes.button,
            colors = ButtonDefaults.textButtonColors(contentColor = OttoTheme.colors.onInk),
        ) {
            Text(action, style = OttoTheme.type.strong, textDecoration = TextDecoration.Underline)
        }
    }
}
