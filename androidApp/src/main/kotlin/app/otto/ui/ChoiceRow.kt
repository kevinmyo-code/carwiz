package app.otto.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun ChoiceRow(name: String, about: String?, selected: Boolean, onClick: () -> Unit) {
    BlockRow(Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick), tallest = OttoSize.settingRow) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            about?.let { Muted(it) }
        }
        RadioRing(selected)
    }
}

@Composable
private fun RadioRing(on: Boolean) {
    Box(Modifier.size(OttoSize.radio).border(if (on) OttoSize.radioOn else OttoStroke.ring, OttoTheme.colors.ink, OttoTheme.shapes.key))
}
