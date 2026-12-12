package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoColors
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import kotlin.math.PI
import kotlin.math.tan

@Immutable
data class TickRow(val count: Int, val height: Dp, val gap: Dp, val start: Dp, val end: Dp) {
    val lean: Dp get() = height * tan(LEAN_DEGREES * PI / 180).toFloat() / 2

    fun tickWidth(rowWidth: Dp): Dp = (rowWidth - start - end - gap * (count - 1)) / count

    fun corners(index: Int, rowWidth: Dp): List<DpOffset> {
        val width = tickWidth(rowWidth)
        val left = start + (width + gap) * index
        return listOf(
            DpOffset(left + lean, 0.dp),
            DpOffset(left + width + lean, 0.dp),
            DpOffset(left + width - lean, height),
            DpOffset(left - lean, height),
        )
    }

    companion object {
        private const val LEAN_DEGREES = 14.0

        val CallMeter = TickRow(count = 24, height = 12.dp, gap = 3.dp, start = 3.dp, end = 3.dp)
        val Checklist = TickRow(count = 12, height = 8.dp, gap = 3.dp, start = 2.dp, end = 2.dp)
        val Monitors = TickRow(count = 7, height = 8.dp, gap = 3.dp, start = 2.dp, end = 12.dp)
    }
}

enum class TickLight { Lit, Unlit, Overdue }

@Composable
fun TickBar(row: TickRow, lights: List<TickLight>, modifier: Modifier = Modifier) {
    require(lights.size == row.count) { "a ${row.count} tick bar got ${lights.size} lights" }
    val colors = OttoTheme.colors
    Canvas(modifier.fillMaxWidth().height(row.height)) {
        lights.forEachIndexed { index, light ->
            val tick = tickPath(row, index)
            drawPath(tick, fill(colors, light))
            edge(colors, light)?.let { edge ->
                clipPath(tick) { drawPath(tick, edge, style = Stroke(OttoStroke.rule.toPx() * 2)) }
            }
        }
    }
}

fun DrawScope.tickPath(row: TickRow, index: Int): Path {
    val corners = row.corners(index, size.width.toDp()).map { Offset(it.x.toPx(), it.y.toPx()) }
    return Path().apply {
        moveTo(corners[0].x, corners[0].y)
        corners.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
}

private fun fill(colors: OttoColors, light: TickLight) = when (light) {
    TickLight.Lit -> colors.ink
    TickLight.Unlit -> colors.tickOff
    TickLight.Overdue -> colors.warning
}

private fun edge(colors: OttoColors, light: TickLight) = when (light) {
    TickLight.Lit -> null
    TickLight.Unlit -> colors.tickOffEdge
    TickLight.Overdue -> colors.warningEdge
}
