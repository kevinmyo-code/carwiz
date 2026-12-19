package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace

@Composable
fun <T> FilterChips(parts: List<T>, picked: T?, word: @Composable (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        parts.forEach { part ->
            val on = part == picked
            Box(
                Modifier.heightIn(min = OttoSize.touch).selectable(selected = on, role = Role.Tab, onClick = { onPick(part) }),
                contentAlignment = Alignment.Center,
            ) {
                Chip(word(part), if (on) ChipTone.Selected else ChipTone.Neutral)
            }
        }
    }
}
