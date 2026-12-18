package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier, line: String? = null) {
    Column(
        modifier.fillMaxWidth().padding(start = OttoSpace.section, end = OttoSpace.section, bottom = OttoSpace.apart),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.lines),
    ) {
        Text(text, Modifier.semantics { heading() }, style = OttoTheme.type.title, color = OttoTheme.colors.ink)
        line?.let { Muted(it) }
    }
}
