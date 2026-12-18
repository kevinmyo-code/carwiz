package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private val trackWidth = 52.dp
private val trackHeight = 32.dp
private val thumb = 24.dp
private val thumbInset = 4.dp

@Composable
fun SwitchRow(title: String, help: String?, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    BlockRow(modifier.toggleable(value = on, role = Role.Switch, onValueChange = onChange), tallest = OttoSize.switchRow) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
            Text(title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            help?.let { Muted(it) }
        }
        Text(
            stringResource(if (on) R.string.switch_on else R.string.switch_off),
            style = OttoTheme.type.label,
            color = if (on) OttoTheme.colors.ink else OttoTheme.colors.muted,
        )
        Track(on)
    }
}

@Composable
private fun Track(on: Boolean) {
    val colors = OttoTheme.colors
    val shape = OttoTheme.shapes.tag
    Box(
        Modifier
            .size(trackWidth, trackHeight)
            .background(if (on) colors.ink else colors.segmentOff, shape)
            .border(OttoStroke.control, if (on) Color.Transparent else colors.line, shape)
            .padding(thumbInset),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(thumb).background(if (on) colors.onInk else colors.card, OttoTheme.shapes.key))
    }
}
