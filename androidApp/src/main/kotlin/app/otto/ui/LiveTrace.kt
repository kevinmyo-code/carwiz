package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import app.otto.garage.TracePoint
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private const val GRID_RULES = 3

@Composable
fun LiveTrace(trace: List<TracePoint>, height: Dp, stroke: Dp, modifier: Modifier = Modifier, grid: Boolean = false) {
    val ink = OttoTheme.colors.ink
    val quiet = OttoTheme.colors.quiet
    val glide = rememberTraceGlide(trace)
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (grid) gridRules(quiet)
        drawPath(tracePath(glide, inset = stroke.toPx()), ink, style = Stroke(stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.gridRules(color: Color) {
    val rule = OttoStroke.rule.toPx()
    repeat(GRID_RULES) { index ->
        val y = rule / 2 + (size.height - rule) * index / (GRID_RULES - 1)
        drawLine(color, Offset(0f, y), Offset(size.width, y), rule)
    }
}

private fun DrawScope.tracePath(glide: TraceGlide, inset: Float): Path = Path().apply {
    var drawing = false
    glide.to.indices.forEach { index ->
        val point = glide.at(index)
        val y = point.y
        if (y == null) {
            drawing = false
        } else {
            val x = inset + point.x.toFloat() * (size.width - 2 * inset)
            val top = size.height - inset - y.toFloat() * (size.height - 2 * inset)
            if (!drawing) moveTo(x, top)
            lineTo(x, top)
            drawing = true
        }
    }
}
