package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoSize
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private val tickMark = 18.dp

@Composable
fun TickBox(ticked: Boolean, label: String, onTick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    val shape = OttoTheme.shapes.key
    Box(
        modifier
            .size(OttoSize.touch)
            .clip(shape)
            .toggleable(value = ticked, role = Role.Checkbox, onValueChange = { if (it) onTick() })
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val box = Modifier.size(OttoSize.tickBox)
        Box(
            if (ticked) box.background(colors.ink, shape) else box.border(OttoStroke.ring, colors.ink, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (ticked) Icon(OttoIcons.Check, contentDescription = null, modifier = Modifier.size(tickMark), tint = colors.onInk)
        }
    }
}
