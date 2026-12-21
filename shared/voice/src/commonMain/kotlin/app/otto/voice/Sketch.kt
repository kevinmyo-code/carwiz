package app.otto.voice

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Sketch(val height: Double, val marks: List<SketchMark>)

data class SketchPoint(val x: Double, val y: Double) {
    operator fun plus(other: SketchPoint): SketchPoint = SketchPoint(x + other.x, y + other.y)

    operator fun minus(other: SketchPoint): SketchPoint = SketchPoint(x - other.x, y - other.y)

    operator fun times(scale: Double): SketchPoint = SketchPoint(x * scale, y * scale)

    val length: Double get() = hypot(x, y)
}

enum class SketchTone { Ink, Muted, Mid, Sunk, Off, Card, Fault, OnFault }

sealed interface SketchMark {
    data class Stroke(val points: List<SketchPoint>, val width: Double, val tone: SketchTone) : SketchMark

    data class Slab(val from: SketchPoint, val to: SketchPoint, val corner: Double, val tone: SketchTone) : SketchMark

    data class Dot(val center: SketchPoint, val radius: Double, val tone: SketchTone) : SketchMark

    data class Fill(val points: List<SketchPoint>, val tone: SketchTone) : SketchMark

    data class Label(val center: SketchPoint, val text: String, val size: Double, val tone: SketchTone) : SketchMark

    data class Pin(val center: SketchPoint, val radius: Double, val number: Int) : SketchMark
}

internal fun at(x: Double, y: Double): SketchPoint = SketchPoint(x, y)

internal fun line(vararg points: SketchPoint, width: Double, tone: SketchTone): SketchMark = SketchMark.Stroke(points.toList(), width, tone)

internal fun ring(center: SketchPoint, radius: Double, width: Double, tone: SketchTone): SketchMark = arc(center, radius, 0.0, FULL_TURN, width, tone)

internal fun arc(center: SketchPoint, radius: Double, fromDegrees: Double, sweepDegrees: Double, width: Double, tone: SketchTone): SketchMark {
    val steps = ceil(abs(sweepDegrees) / DEGREES_PER_STEP).toInt().coerceAtLeast(1)
    return SketchMark.Stroke((0..steps).map { onCircle(center, radius, fromDegrees + sweepDegrees * it / steps) }, width, tone)
}

internal fun onCircle(center: SketchPoint, radius: Double, degrees: Double): SketchPoint {
    val radians = degrees * PI / HALF_TURN
    return at(center.x + radius * cos(radians), center.y + radius * sin(radians))
}

internal fun part(from: SketchPoint, to: SketchPoint, edge: Double): List<SketchMark> = listOf(
    SketchMark.Slab(from, to, 0.0, SketchTone.Sunk),
    line(from, at(to.x, from.y), to, at(from.x, to.y), from, width = edge, tone = SketchTone.Muted),
)

private const val FULL_TURN = 360.0
private const val HALF_TURN = 180.0
private const val DEGREES_PER_STEP = 6.0
