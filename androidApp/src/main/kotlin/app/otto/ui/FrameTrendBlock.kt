package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.garage.ChartPoint
import app.otto.garage.DriveTrend
import app.otto.garage.readingName
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import kotlin.math.roundToInt

private val TREND_HEIGHT = 120.dp
private val TREND_EDGE = 4.dp

@Composable
fun FrameTrendBlock(trend: DriveTrend, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    Block(modifier, head = stringResource(R.string.freeze_frame_trend, readingName(trend.reading))) {
        Canvas(Modifier.fillMaxWidth().height(TREND_HEIGHT).clearAndSetSemantics {}) {
            val edge = TREND_EDGE.toPx()
            fun place(point: ChartPoint) = Offset((point.x * size.width).toFloat(), (edge + (1 - point.y) * (size.height - 2 * edge)).toFloat())
            trend.codeSet?.let { x ->
                val at = (x * size.width).toFloat()
                drawLine(colors.fault, Offset(at, 0f), Offset(at, size.height), MARK_WIDTH.toPx())
            }
            drawChartLine(trend.line.map(::place), colors.ink)
        }
        TrendLabels(trend)
    }
}

@Composable
private fun TrendLabels(trend: DriveTrend) {
    Layout(
        content = {
            Muted(monthAndDay(trend.from))
            Muted(stringResource(R.string.freeze_frame_today))
            if (trend.codeSet != null) Text(stringResource(R.string.drive_history_code_set), style = OttoTheme.type.label, color = OttoTheme.colors.fault)
        },
    ) { measurables, constraints ->
        val placed = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val (start, today) = placed
        val width = constraints.maxWidth
        val gap = OttoSpace.near.roundToPx()
        val markSpan = trend.codeSet?.let { x ->
            val left = ((x * width).roundToInt() - placed[2].width / 2).coerceIn(0, width - placed[2].width)
            left until left + placed[2].width
        }
        layout(width, placed.maxOf { it.height }) {
            if (markSpan == null || markSpan.first >= start.width + gap) start.place(0, 0)
            if (markSpan == null || markSpan.last + gap < width - today.width) today.place(width - today.width, 0)
            markSpan?.let { placed[2].place(it.first, 0) }
        }
    }
}
