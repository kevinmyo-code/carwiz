package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

@Composable
fun CallBlock(text: String, about: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val onCall = OttoTheme.colors.onCall
    Column(
        modifier
            .clip(OttoTheme.shapes.card)
            .background(OttoTheme.colors.call)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
    ) {
        Icon(OttoIcons.Dial, contentDescription = null, tint = onCall, modifier = Modifier.weight(1f).dialClearOfWords())
        Column(Modifier.padding(start = OttoSize.callBlockPadding, end = OttoSize.callBlockPadding, bottom = OttoSize.callBlockPadding)) {
            Text(text, style = OttoTheme.type.hero, color = onCall)
            about?.let { Text(it, style = OttoTheme.type.body, color = onCall) }
        }
    }
}

private fun Modifier.dialClearOfWords(): Modifier = layout { dial, room ->
    val size = OttoSize.dialMark.roundToPx()
    val mark = dial.measure(Constraints.fixed(size, size))
    layout(room.maxWidth, room.maxHeight) {
        mark.placeRelative(room.maxWidth - size + OttoSize.dialPastRight.roundToPx(), minOf(-OttoSize.dialPastTop.roundToPx(), room.maxHeight - size))
    }
}
