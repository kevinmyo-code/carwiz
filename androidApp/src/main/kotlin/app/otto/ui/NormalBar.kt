package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import app.otto.cartools.FrameBar
import app.otto.cartools.FrameVerdict
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

private val DOT = 16.dp
private val DOT_RING = 3.dp
private const val NORMAL_SHADE = 0.45f

@Composable
fun NormalBar(bar: FrameBar, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    val outside = bar.normal?.verdict.let { it == FrameVerdict.High || it == FrameVerdict.Low }
    val dot = if (outside) colors.fault else colors.ink
    val shade = colors.muted.copy(alpha = NORMAL_SHADE)
    Canvas(modifier.fillMaxWidth().height(DOT)) {
        val radius = DOT.toPx() / 2
        val track = OttoSize.segment.toPx()
        val top = (size.height - track) / 2
        val ends = CornerRadius(track / 2)
        val x = { fraction: Double -> radius + fraction.toFloat() * (size.width - 2 * radius) }
        drawRoundRect(colors.segmentOff, Offset(0f, top), Size(size.width, track), ends)
        bar.normal?.let { drawRoundRect(shade, Offset(x(it.from), top), Size(x(it.to) - x(it.from), track), ends) }
        val center = Offset(x(bar.dot), size.height / 2)
        drawCircle(colors.card, radius, center)
        drawCircle(dot, radius - DOT_RING.toPx(), center)
    }
}
