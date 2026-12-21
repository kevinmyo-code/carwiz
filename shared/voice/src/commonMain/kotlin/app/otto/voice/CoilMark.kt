package app.otto.voice

internal class CoilMark(private val pen: SketchPen, private val frame: SketchFrame, private val center: SketchPoint, private val half: SketchPoint, private val outward: Int) {
    private val halfLength get() = half.x
    private val halfWidth get() = half.y

    fun draw(number: Int, bad: Boolean) {
        val body = if (bad) SketchTone.OnFault else SketchTone.Muted
        val hole = if (bad) SketchTone.Fault else SketchTone.Card
        slab(-1.0, 1.0, 1.0, 0.62 * halfWidth, if (bad) SketchTone.Fault else SketchTone.Mid)
        if (!bad) slab(-1.0, 1.0, 1.0, 0.52 * halfWidth, SketchTone.Card, inset = WELL_RIM)
        slab(0.50, 0.84, 0.42, 0.010, if (bad) SketchTone.OnFault else SketchTone.Ink)
        slab(0.60, 0.65, 0.42, 0.0, hole)
        pen.dot(spot(-0.62), 0.36 * halfWidth, body)
        slab(-0.60, 0.54, 0.70, 0.022, body)
        pen.dot(spot(-0.64), 0.15 * halfWidth, hole)
        pen.label(center, number.toString(), minOf(1.05 * halfWidth, BIGGEST_NUMBER), if (bad) SketchTone.Fault else SketchTone.Card)
    }

    private fun spot(share: Double): SketchPoint = center + frame.box(share * halfLength * outward, 0.0)

    private fun slab(from: Double, to: Double, widthShare: Double, corner: Double, tone: SketchTone, inset: Double = 0.0) {
        val side = frame.box(0.0, widthShare * halfWidth)
        pen.slab(spot(from) - side, spot(to) + side, corner, tone, inset)
    }

    private companion object {
        const val WELL_RIM = 0.010
        const val BIGGEST_NUMBER = 0.07
    }
}

internal fun SketchPen.cylinderDisc(center: SketchPoint, radius: Double, number: Int, bad: Boolean) {
    dot(center, radius, if (bad) SketchTone.Fault else SketchTone.Mid)
    if (!bad) dot(center, radius - 0.010, SketchTone.Sunk)
    label(center, number.toString(), radius * 0.95, if (bad) SketchTone.OnFault else SketchTone.Muted)
}

internal fun SketchPen.count(center: SketchPoint, misfires: Int, bad: Boolean) {
    val said = misfires.toString()
    if (bad) centered(center, at((0.052 + 0.028 * said.length) / 2, COUNT_PILL), COUNT_PILL, SketchTone.Fault)
    label(center, said, COUNT_SIZE, if (bad) SketchTone.OnFault else SketchTone.Muted)
}

private const val COUNT_PILL = 0.034
private const val COUNT_SIZE = 0.05
