package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun FactRow(name: String, value: String, style: TextStyle = OttoTheme.type.heading) {
    Rule()
    FlowRow(
        Modifier.fillMaxWidth().heightIn(min = OttoSize.touch).padding(vertical = OttoSpace.near).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.padding(end = OttoSpace.row), style = OttoTheme.type.body, color = OttoTheme.colors.muted)
        Text(value, style = style, color = OttoTheme.colors.ink)
    }
}
