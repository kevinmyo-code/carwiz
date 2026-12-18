package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun Banner(
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    actions: (@Composable FlowRowScope.() -> Unit)? = null,
) {
    val words: @Composable () -> Unit = {
        Text(title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        line?.let { Muted(it) }
        actions?.let {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(OttoSpace.apart),
                verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
                content = it,
            )
        }
    }
    if (LocalSurface.current == Surface.Block) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) { words() }
    } else {
        Block(modifier) { words() }
    }
}
