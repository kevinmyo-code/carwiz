package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private const val WIDEST = 0.8f
private val tuckedCorner = CornerSize(6.dp)

@Composable
fun ChatLine(fromUser: Boolean, speaker: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = OttoTheme.colors
    val tile = OttoTheme.shapes.tile
    val shape = if (fromUser) tile.copy(bottomEnd = tuckedCorner) else tile.copy(bottomStart = tuckedCorner)
    Box(modifier.fillMaxWidth(), contentAlignment = if (fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier
                .atMostOfRow(WIDEST)
                .background(if (fromUser) colors.sunk else colors.card, shape)
                .padding(start = OttoSize.bubbleSides, end = OttoSize.bubbleSides, top = OttoSpace.row, bottom = OttoSize.bubbleBelow),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.lines),
        ) {
            Text(speaker, style = OttoTheme.type.small, color = colors.muted)
            content()
        }
    }
}

@Composable
fun ChatText(text: String, fromUser: Boolean) {
    Text(text, style = if (fromUser) OttoTheme.type.lead else OttoTheme.type.speech, color = OttoTheme.colors.ink)
}

private fun Modifier.atMostOfRow(fraction: Float) = layout { measurable, constraints ->
    val widest = (constraints.maxWidth * fraction).toInt()
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = widest))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}
