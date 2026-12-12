package app.otto.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun Banner(
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    actions: (@Composable FlowRowScope.() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .border(OttoStroke.control, OttoTheme.colors.line, OttoTheme.shapes.banner)
            .padding(OttoSpace.gutter),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        Text(title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        line?.let { Muted(it) }
        actions?.let {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
                verticalArrangement = Arrangement.spacedBy(OttoSpace.row),
                content = it,
            )
        }
    }
}
