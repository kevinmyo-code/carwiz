package app.otto.voice

import app.otto.model.LeakZone

object LeakSketch {
    const val PIN_RADIUS = 0.037

    fun of(map: LeakMap): Sketch {
        val pen = SketchPen()
        val bay = EngineBay.of(EngineShape(map.drawing.plan), pen)
        pen.carNose()
        bay.draw(map.spots.map { it.zone }.toSet())
        map.spots.forEachIndexed { index, spot ->
            val nth = map.spots.take(index).count { it.zone == spot.zone }
            pin(pen, bay.spot(spot.zone, nth), index + 1)
        }
        return pen.sketch()
    }

    private fun pin(pen: SketchPen, center: SketchPoint, number: Int) {
        pen.dot(center, PIN_RADIUS + PIN_HALO, SketchTone.Card)
        pen.marks += SketchMark.Pin(center, PIN_RADIUS, number)
    }

    private const val PIN_HALO = 0.008
}

internal abstract class EngineBay(protected val shape: EngineShape, protected val pen: SketchPen, protected val frame: SketchFrame) {
    protected val parts = EngineParts(pen, frame, shape, rowsFrom = FIRST_ROW, rowsTo = LAST_ROW)

    protected abstract val spots: Map<LeakZone, List<SketchPoint>>

    abstract fun draw(zones: Set<LeakZone>)

    fun spot(zone: LeakZone, nth: Int): SketchPoint {
        val known = spots.getValue(zone)
        return known.getOrElse(nth) { known.last() + at(0.0, PAST_THE_LAST) * (nth - known.lastIndex).toDouble() }
    }

    protected fun engine(zones: Set<LeakZone>) {
        parts.engine()
        shape.banks.forEach { bank -> repeat(shape.rows) { row -> pen.plugCover(parts.seat(bank, row), frame, bank, parts.pitch) } }
        if (LeakZone.OilFillerCap in zones) pen.oilCap(oilCapAt)
        if (LeakZone.ValveCoverVent in zones) pen.plate(coverVentAt)
        if (LeakZone.IntakeRunnerValve in zones) pen.plate(runnerValveAt)
    }

    protected val oilCapAt: SketchPoint get() = frame.at(shape.banks.first().middle, OIL_CAP)
    protected val coverVentAt: SketchPoint get() = frame.at(shape.banks.last().middle, betweenRows(shape.rows - 1))
    protected abstract val runnerValveAt: SketchPoint

    protected fun betweenRows(row: Int): Double = FIRST_ROW + row.toDouble() / shape.rows * (LAST_ROW - FIRST_ROW)

    companion object {
        private const val FIRST_ROW = 0.13
        private const val LAST_ROW = 0.98
        private const val OIL_CAP = 0.075
        private const val PAST_THE_LAST = 0.095

        fun of(shape: EngineShape, pen: SketchPen): EngineBay = when {
            shape.vee && shape.crosswise -> CrosswiseVeeBay(shape, pen)
            shape.vee -> LengthwiseVeeBay(shape, pen)
            shape.crosswise -> CrosswiseInlineBay(shape, pen)
            else -> LengthwiseInlineBay(shape, pen)
        }
    }
}
