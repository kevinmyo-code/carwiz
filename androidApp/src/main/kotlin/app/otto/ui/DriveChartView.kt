package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import app.otto.garage.ChartPoint
import app.otto.garage.DriveChart
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val CHART_HEIGHT = 180.dp
private val LINE_WIDTH = 2.5.dp
private val MARK_WIDTH = 2.dp
private val MARK_DOT = 8.dp

@Composable
fun DriveChartView(chart: DriveChart, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    Column(modifier.fillMaxWidth().clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Canvas(Modifier.fillMaxWidth().height(CHART_HEIGHT)) {
            val top = MARK_DOT.toPx() * 2
            val plot = size.height - top
            fun place(point: ChartPoint) = Offset((point.x * size.width).toFloat(), (top + (1 - point.y) * plot).toFloat())
            chart.marks.forEach { mark ->
                val x = (mark.x * size.width).toFloat()
                drawLine(colors.fault, Offset(x, MARK_DOT.toPx()), Offset(x, size.height), MARK_WIDTH.toPx())
                drawCircle(colors.warning, MARK_DOT.toPx(), Offset(x, MARK_DOT.toPx()))
            }
            chart.lines.forEach { line -> drawLine(line.map(::place), colors.ink) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            chart.ticks.forEach { Muted(clockTime(it)) }
        }
    }
}

private fun DrawScope.drawLine(points: List<Offset>, color: Color) {
    if (points.size == 1) return drawCircle(color, LINE_WIDTH.toPx(), points.single())
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(path, color, style = Stroke(LINE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
fun CodeSetLegend(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Lamp(OttoTheme.colors.warning)
        Text(text, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
    }
}
