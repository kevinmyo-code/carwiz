package app.otto.voice

internal class SketchFrame(private val crosswise: Boolean, private val x: Double, private val y: Double, val width: Double, val height: Double) {
    fun at(across: Double, along: Double): SketchPoint =
        if (crosswise) SketchPoint(x + (1 - along) * width, y + across * height) else SketchPoint(x + across * width, y + along * height)

    fun box(halfAcross: Double, halfAlong: Double): SketchPoint =
        if (crosswise) SketchPoint(halfAlong, halfAcross) else SketchPoint(halfAcross, halfAlong)

    val alongLength: Double get() = if (crosswise) width else height
    val acrossLength: Double get() = if (crosswise) height else width
}

internal class SketchPen {
    val marks: MutableList<SketchMark> = mutableListOf()

    fun slab(a: SketchPoint, b: SketchPoint, corner: Double, tone: SketchTone, inset: Double = 0.0) {
        val from = SketchPoint(minOf(a.x, b.x) + inset, minOf(a.y, b.y) + inset)
        val to = SketchPoint(maxOf(a.x, b.x) - inset, maxOf(a.y, b.y) - inset)
        marks += SketchMark.Slab(from, to, minOf(corner, (to.x - from.x) / 2, (to.y - from.y) / 2), tone)
    }

    fun centered(center: SketchPoint, half: SketchPoint, corner: Double, tone: SketchTone, inset: Double = 0.0) = slab(center - half, center + half, corner, tone, inset)

    fun rimmed(a: SketchPoint, b: SketchPoint, corner: Double, tone: SketchTone, rim: Double = RIM) {
        slab(a, b, corner, SketchTone.Mid)
        slab(a, b, corner - rim, tone, inset = rim)
    }

    fun dot(center: SketchPoint, radius: Double, tone: SketchTone) {
        marks += SketchMark.Dot(center, radius, tone)
    }

    fun stroke(points: List<SketchPoint>, width: Double, tone: SketchTone) {
        marks += SketchMark.Stroke(points, width, tone)
    }

    fun stroke(from: SketchPoint, to: SketchPoint, width: Double, tone: SketchTone) = stroke(listOf(from, to), width, tone)

    fun fill(points: List<SketchPoint>, tone: SketchTone) {
        marks += SketchMark.Fill(points, tone)
    }

    fun label(center: SketchPoint, text: String, size: Double, tone: SketchTone) {
        marks += SketchMark.Label(center, text, size, tone)
    }

    fun tube(points: List<SketchPoint>, width: Double, edge: SketchTone, rim: Double = TUBE_RIM) {
        stroke(points, width, edge)
        stroke(points, width - 2 * rim, SketchTone.Off)
    }

    fun hose(points: List<SketchPoint>, width: Double = HOSE) {
        stroke(points, width + HALO, SketchTone.Card)
        stroke(points, width, SketchTone.Muted)
    }

    fun sketch(): Sketch = Sketch(marks.maxOf(::bottom) + EDGE, marks.toList())

    private fun bottom(mark: SketchMark): Double = when (mark) {
        is SketchMark.Stroke -> mark.points.maxOf { it.y } + mark.width / 2
        is SketchMark.Slab -> mark.to.y
        is SketchMark.Dot -> mark.center.y + mark.radius
        is SketchMark.Fill -> mark.points.maxOf { it.y }
        is SketchMark.Label -> mark.center.y + mark.size / 2
        is SketchMark.Pin -> mark.center.y + mark.radius
    }

    companion object {
        private const val EDGE = 0.005
        const val RIM = 0.011
        const val TUBE_RIM = 0.009
        const val HOSE = 0.014
        const val HALO = 0.012
    }
}

internal fun rounded(points: List<SketchPoint>, radius: Double): List<SketchPoint> {
    val bends = points.windowed(3).flatMap { (before, corner, after) -> bend(before, corner, after, radius) }
    return listOf(points.first()) + bends + points.last()
}

private fun bend(before: SketchPoint, corner: SketchPoint, after: SketchPoint, radius: Double): List<SketchPoint> {
    val start = towards(corner, before, radius)
    val end = towards(corner, after, radius)
    return (0..BEND_STEPS).map { step ->
        val t = step.toDouble() / BEND_STEPS
        start * ((1 - t) * (1 - t)) + corner * (2 * (1 - t) * t) + end * (t * t)
    }
}

private fun towards(from: SketchPoint, to: SketchPoint, radius: Double): SketchPoint {
    val span = to - from
    return from + span * (minOf(radius, span.length / 2) / span.length)
}

private const val BEND_STEPS = 8
