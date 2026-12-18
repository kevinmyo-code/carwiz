package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun Note(text: String, line: String? = null) {
    Column(Modifier.padding(horizontal = OttoSpace.section, vertical = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        line?.let { Muted(it) }
    }
}

@Composable
fun Lamp(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(OttoSize.lamp).background(color, OttoTheme.shapes.key))
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
}
