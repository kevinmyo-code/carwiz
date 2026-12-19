package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val valueGap = 6.dp
private const val LINE_ROWS = 2

@Composable
fun Tile(label: String, value: String, valueStyle: TextStyle, onClick: (() -> Unit)?, modifier: Modifier = Modifier, line: String? = null) {
    TileFace(onClick, modifier) {
        Text(label, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        Spacer(Modifier.height(valueGap))
        Text(value, style = valueStyle, color = OttoTheme.colors.ink)
        line?.let {
            Spacer(Modifier.height(OttoSpace.lines))
            Text(it, style = OttoTheme.type.small, color = OttoTheme.colors.ink, maxLines = LINE_ROWS, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TileFace(onClick: (() -> Unit)?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(OttoTheme.colors.card, OttoTheme.shapes.tile)
            .then(onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier)
            .semantics(mergeDescendants = true) {}
            .padding(start = OttoSize.tileSides, end = OttoSize.tileSides, top = OttoSize.tileTop, bottom = OttoSize.tileSides),
        content = content,
    )
}
