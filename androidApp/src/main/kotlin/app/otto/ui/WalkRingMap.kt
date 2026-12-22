package app.otto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.otto.garage.walk.SLOTS
import app.otto.garage.walk.SLOT_DEGREES
import app.otto.theme.OttoTheme
import kotlin.math.cos
import kotlin.math.sin

private const val FRONT_IS_AT_THE_BOTTOM = 90f
private const val SLOT_SHARE = 0.62f
private const val CAR_WIDTH = 0.26f
private const val CAR_LENGTH = 0.52f
private const val GLASS_FROM_NOSE = 0.3f
private const val GLASS_LENGTH = 0.14f
private val ring = 8.dp
private val you = 9.dp
private val yourEdge = 3.dp
internal val walkMapSize = 116.dp

@Composable
fun WalkRingMap(filled: Set<Int>, bearing: () -> Double?, about: String, modifier: Modifier = Modifier, size: Dp = walkMapSize) {
    val colors = OttoTheme.colors
    Canvas(modifier.size(size).semantics { contentDescription = about }) {
        val radius = this.size.minDimension / 2 - you.toPx() - yourEdge.toPx()
        val corner = center - Offset(radius, radius)
        repeat(SLOTS) { slot ->
            val sweep = SLOT_DEGREES.toFloat() * SLOT_SHARE
            drawArc(
                if (slot in filled) colors.ink else colors.segmentOff,
                startAngle = (FRONT_IS_AT_THE_BOTTOM + slot * SLOT_DEGREES).toFloat() - sweep / 2,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = corner,
                size = Size(radius * 2, radius * 2),
                style = Stroke(ring.toPx(), cap = StrokeCap.Butt),
            )
        }
        drawCar(colors.muted, colors.card)
        bearing()?.let {
            val angle = Math.toRadians(it)
            val place = center + Offset((-sin(angle) * radius).toFloat(), (cos(angle) * radius).toFloat())
            drawCircle(colors.card, you.toPx() + yourEdge.toPx(), place)
            drawCircle(colors.ink, you.toPx(), place)
        }
    }
}

private fun DrawScope.drawCar(body: Color, glass: Color) {
    val car = Size(size.width * CAR_WIDTH, size.height * CAR_LENGTH)
    val corner = center - Offset(car.width / 2, car.height / 2)
    drawRoundRect(body, corner, car, CornerRadius(car.width / 3))
    val windshield = Size(car.width * SLOT_SHARE, car.height * GLASS_LENGTH)
    val top = corner.y + car.height * (1 - GLASS_FROM_NOSE) - windshield.height
    drawRoundRect(glass, Offset(center.x - windshield.width / 2, top), windshield, CornerRadius(windshield.height / 3))
}
