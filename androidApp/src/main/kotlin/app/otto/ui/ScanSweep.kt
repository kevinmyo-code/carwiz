package app.otto.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoTheme

private const val PASS_MS = 1800
private const val STILL_PLACE = 0.5f
private val sweepHeight = 88.dp
private val carSize = 120.dp
private val barWidth = 4.dp

@Composable
fun ScanSweep(modifier: Modifier = Modifier) {
    val place = if (LocalReducedMotion.current) ({ STILL_PLACE }) else movingPlace()
    val car = rememberVectorPainter(OttoIcons.Car)
    val unread = ColorFilter.tint(OttoTheme.colors.segmentOff)
    val scan = OttoTheme.colors.scan
    val read = ColorFilter.tint(scan)
    Canvas(modifier.fillMaxWidth().height(sweepHeight)) {
        val side = Size(carSize.toPx(), carSize.toPx())
        val bar = Size(barWidth.toPx(), size.height)
        val barAt = side.width * place()
        translate((size.width - side.width) / 2, (size.height - side.height) / 2) {
            with(car) {
                draw(side, colorFilter = unread)
                clipRect(right = barAt, bottom = side.height) { draw(side, colorFilter = read) }
            }
        }
        val barLeft = (size.width - side.width) / 2 + barAt - bar.width / 2
        drawRoundRect(scan, Offset(barLeft, 0f), bar, CornerRadius(bar.width / 2))
    }
}

@Composable
private fun movingPlace(): () -> Float {
    val sweep = rememberInfiniteTransition("scan").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PASS_MS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    return { sweep.value }
}
