package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier, line: String? = null, lamp: Color? = null) {
    Column(
        modifier.fillMaxWidth().padding(start = OttoSpace.section, end = OttoSpace.section, bottom = OttoSpace.apart),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.lines),
    ) {
        Text(text, Modifier.semantics { heading() }, style = OttoTheme.type.title, color = OttoTheme.colors.ink)
        line?.let {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
                lamp?.let { color -> Lamp(color) }
                Muted(it)
            }
        }
    }
}
