package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

enum class Surface { Page, Block }

val LocalSurface = staticCompositionLocalOf { Surface.Page }

@Composable
fun Block(
    modifier: Modifier = Modifier,
    head: String? = null,
    note: String? = null,
    padding: PaddingValues = PaddingValues(OttoSpace.block),
    spacing: Dp = OttoSpace.near,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().background(OttoTheme.colors.card, OttoTheme.shapes.card).padding(padding)) {
        CompositionLocalProvider(LocalSurface provides Surface.Block) {
            head?.let { BlockHead(it, note) }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
        }
    }
}

@Composable
fun ListBlock(modifier: Modifier = Modifier, head: String? = null, note: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val top = if (head == null) OttoSpace.tight else OttoSpace.block
    val padding = PaddingValues(start = OttoSpace.block, end = OttoSpace.block, top = top, bottom = OttoSpace.tight)
    Block(modifier, head, note, padding, spacing = 0.dp, content = content)
}

@Composable
private fun BlockHead(head: String, note: String?) {
    FlowRow(Modifier.fillMaxWidth().padding(bottom = OttoSpace.tight).semantics { heading() }, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(head, Modifier.padding(end = OttoSpace.near), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
        note?.let { Text(it, style = OttoTheme.type.small, color = OttoTheme.colors.muted) }
    }
}

@Composable
fun Rule(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = OttoStroke.rule, color = OttoTheme.colors.quiet)
}

@Composable
fun <T> Ruled(items: List<T>, row: @Composable (T) -> Unit) {
    items.forEachIndexed { index, item ->
        if (index > 0) Rule()
        row(item)
    }
}

@Composable
fun BlockRow(
    modifier: Modifier = Modifier,
    tallest: Dp = OttoSize.listRow,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(OttoSpace.row),
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = tallest).padding(vertical = OttoSpace.near),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun BlockLine(text: String) {
    Muted(text, Modifier.padding(bottom = OttoSpace.row))
}
