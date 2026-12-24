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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

enum class Surface { Page, Block }

enum class BlockTone { Plain, Otto }

val LocalSurface = staticCompositionLocalOf { Surface.Page }

@Composable
fun Block(
    modifier: Modifier = Modifier,
    head: String? = null,
    note: String? = null,
    padding: PaddingValues = PaddingValues(OttoSpace.block),
    spacing: Dp = OttoSpace.near,
    tone: BlockTone = BlockTone.Plain,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fill = when (tone) {
        BlockTone.Plain -> OttoTheme.colors.card
        BlockTone.Otto -> OttoTheme.colors.call
    }
    Column(modifier.fillMaxWidth().background(fill, OttoTheme.shapes.card).padding(padding)) {
        CompositionLocalProvider(LocalSurface provides Surface.Block) {
            head?.let { BlockHead(it, note, tone) }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
        }
    }
}

@Composable
fun ListBlock(
    modifier: Modifier = Modifier,
    head: String? = null,
    note: String? = null,
    tone: BlockTone = BlockTone.Plain,
    content: @Composable ColumnScope.() -> Unit,
) {
    val top = if (head == null) OttoSpace.tight else OttoSpace.block
    val padding = PaddingValues(start = OttoSpace.block, end = OttoSpace.block, top = top, bottom = OttoSpace.tight)
    Block(modifier, head, note, padding, spacing = 0.dp, tone = tone, content = content)
}

@Composable
private fun BlockHead(head: String, note: String?, tone: BlockTone) {
    val color = when (tone) {
        BlockTone.Plain -> OttoTheme.colors.muted
        BlockTone.Otto -> OttoTheme.colors.onCall
    }
    FlowRow(Modifier.fillMaxWidth().padding(bottom = OttoSpace.tight).semantics { heading() }, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(head, Modifier.padding(end = OttoSpace.near), style = OttoTheme.type.label, color = color)
        note?.let { Text(it, style = OttoTheme.type.small, color = color) }
    }
}

@Composable
fun Rule(modifier: Modifier = Modifier, color: Color = OttoTheme.colors.quiet) {
    HorizontalDivider(modifier, thickness = OttoStroke.rule, color = color)
}

@Composable
fun <T> Ruled(items: List<T>, rule: Color = OttoTheme.colors.quiet, row: @Composable (T) -> Unit) {
    items.forEachIndexed { index, item ->
        if (index > 0) Rule(color = rule)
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
fun BlockLine(text: String, color: Color = OttoTheme.colors.muted) {
    Text(text, Modifier.padding(bottom = OttoSpace.row), style = OttoTheme.type.small, color = color)
}
