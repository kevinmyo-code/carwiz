package app.otto.voice

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

internal fun SketchPen.arrow(from: SketchPoint, to: SketchPoint, bulge: SketchPoint) {
    val path = (0..ARROW_STEPS).map { step ->
        val t = step.toDouble() / ARROW_STEPS
        from + (to - from) * t + bulge * sin(PI * t)
    }
    val lead = to - path[ARROW_STEPS - AIM_STEPS]
    val aim = lead * (1 / lead.length)
    val shaft = path.filter { (it - to).length > HEAD_LENGTH * 0.75 }
    stroke(shaft, ARROW + 2 * ARROW_HALO, SketchTone.Card)
    fill(arrowHead(to, aim, HALO_SCALE), SketchTone.Card)
    stroke(shaft, ARROW, SketchTone.Ink)
    fill(arrowHead(to, aim, 1.0), SketchTone.Ink)
}

private fun arrowHead(tip: SketchPoint, aim: SketchPoint, scale: Double): List<SketchPoint> {
    val middle = tip - aim * (HEAD_LENGTH / 2)
    val side = at(-aim.y, aim.x) * HEAD_HALF_WIDTH
    val back = tip - aim * HEAD_LENGTH
    return listOf(tip, back + side, back - side).map { middle + (it - middle) * scale }
}

internal fun SketchPen.dashedRing(center: SketchPoint, half: SketchPoint, corner: Double, tone: SketchTone) {
    val corners = listOf(at(half.x, -half.y), at(half.x, half.y), at(-half.x, half.y), at(-half.x, -half.y))
    val top = at(0.0, -half.y)
    val outline = evenly(rounded(listOf(top) + corners + top, corner).map { center + it })
    outline.indices.chunked(DASH_STEPS + GAP_STEPS).forEach { period ->
        stroke(period.take(DASH_STEPS).map(outline::get), DASH, tone)
    }
}

private fun evenly(points: List<SketchPoint>): List<SketchPoint> = points.zipWithNext().flatMap { (a, b) ->
    val steps = ceil((b - a).length / DASH_STEP).toInt().coerceAtLeast(1)
    (0 until steps).map { a + (b - a) * (it.toDouble() / steps) }
}

private const val ARROW_STEPS = 28
private const val AIM_STEPS = 4
private const val ARROW = 0.017
private const val ARROW_HALO = 0.009
private const val HEAD_LENGTH = 0.046
private const val HEAD_HALF_WIDTH = 0.029
private const val HALO_SCALE = 1.55
private const val DASH = 0.011
private const val DASH_STEP = 0.004
private const val DASH_STEPS = 6
private const val GAP_STEPS = 5
