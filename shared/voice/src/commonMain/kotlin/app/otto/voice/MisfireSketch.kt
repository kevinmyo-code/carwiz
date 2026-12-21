package app.otto.voice

import app.otto.model.IgnitionCoils
import app.otto.model.MisfireSpot
import app.otto.model.NumberedEngine

object MisfireSketch {
    fun of(map: MisfireMap): Sketch = when (val engine = map.engine) {
        is MisfireEngine.Known -> EngineCloseUp(map, engine.engine).sketch()
        is MisfireEngine.Unmapped -> numberedRow(map, engine.cylinders)
    }

    private fun numberedRow(map: MisfireMap, cylinders: Int?): Sketch {
        val named = map.spot.now + listOfNotNull((map.spot as? MisfireSpot.Moved)?.from) + map.counts?.byCylinder?.keys.orEmpty()
        val count = maxOf(cylinders ?: 0, named.max(), FEWEST_IN_ROW)
        val pitch = 1.0 / count
        val radius = minOf(0.38 * pitch, 0.075)
        val pen = SketchPen()
        (1..count).forEach { cylinder ->
            val center = at((cylinder - 0.5) * pitch, ROW_MIDDLE)
            val bad = cylinder in map.spot.now
            pen.cylinderDisc(center, radius, cylinder, bad)
            map.counts?.byCylinder?.get(cylinder)?.let { pen.count(at(center.x, ROW_COUNTS), it, bad) }
        }
        (map.spot as? MisfireSpot.Moved)?.let { moved ->
            pen.dashedRing(at((moved.from - 0.5) * pitch, ROW_MIDDLE), at(radius, radius), radius, SketchTone.Fault)
        }
        return pen.sketch()
    }

    private const val FEWEST_IN_ROW = 4
    private const val ROW_MIDDLE = 0.09
    private const val ROW_COUNTS = 0.225
}

private class EngineCloseUp(private val map: MisfireMap, private val engine: NumberedEngine) {
    private val shape = EngineShape(engine.plan)
    private val frame = frameFor(shape)
    private val pen = SketchPen()
    private val parts = EngineParts(pen, frame, shape, rowsFrom = 0.025, rowsTo = 0.975)
    private val coilHalf = at(
        shape.banks.first().width * frame.acrossLength * (if (shape.vee) 0.80 else 0.74) / 2,
        minOf(0.74 * parts.pitch, WIDEST_COIL) / 2,
    )

    fun sketch(): Sketch {
        pen.carNose()
        parts.engine()
        engine.banks.forEachIndexed { bank, numbers -> numbers.forEachIndexed { row, cylinder -> cylinder(shape.banks[bank], row, cylinder) } }
        (map.spot as? MisfireSpot.Moved)?.let(::moved)
        map.swap?.let { (from, to) ->
            hop(from, to, side = -1)
            hop(to, from, side = 1)
        }
        return pen.sketch()
    }

    private fun cylinder(bank: BankShape, row: Int, number: Int) {
        val bad = number in map.spot.now
        val seat = parts.seat(bank, row)
        when (engine.plan.coils) {
            IgnitionCoils.OnePerCylinder -> CoilMark(pen, frame, seat, coilHalf, bank.outward).draw(number, bad)
            IgnitionCoils.Shared -> pen.cylinderDisc(seat, coilHalf.y, number, bad)
        }
        map.counts?.byCylinder?.get(number)?.let { misfires ->
            val across = if (bank.outward > 0) (if (shape.vee) VEE_COUNTS else INLINE_COUNTS) else 1 - VEE_COUNTS
            pen.count(frame.at(across, parts.along(row)), misfires, bad)
        }
    }

    private fun moved(moved: MisfireSpot.Moved) {
        val seat = seatOf(moved.from) ?: return
        when (engine.plan.coils) {
            IgnitionCoils.Shared -> pen.dashedRing(seat, at(coilHalf.y, coilHalf.y), coilHalf.y, SketchTone.Fault)
            IgnitionCoils.OnePerCylinder -> {
                pen.dashedRing(seat, frame.box(coilHalf.x, coilHalf.y), coilHalf.y * 0.62, SketchTone.Fault)
                if (engine.seatOf(moved.from)?.bank == engine.seatOf(moved.to)?.bank) hop(moved.from, moved.to, side = -1)
            }
        }
    }

    private fun hop(from: Int, to: Int, side: Int) {
        val start = seatOf(from) ?: return
        val end = seatOf(to) ?: return
        val edge = frame.box(side * (coilHalf.x + ARROW_GAP), 0.0)
        pen.arrow(start + edge, end + edge, frame.box(side * ARROW_BULGE, 0.0))
    }

    private fun seatOf(cylinder: Int): SketchPoint? = engine.seatOf(cylinder)?.let { parts.seat(shape.banks[it.bank], it.row) }

    private companion object {
        const val WIDEST_COIL = 0.165
        const val INLINE_COUNTS = 0.93
        const val VEE_COUNTS = 0.935
        const val ARROW_GAP = 0.004
        const val ARROW_BULGE = 0.07

        fun frameFor(shape: EngineShape): SketchFrame = when {
            shape.vee && shape.crosswise -> SketchFrame(crosswise = true, x = 0.0, y = 0.10, width = 0.86, height = 0.86)
            shape.vee -> SketchFrame(crosswise = false, x = 0.0, y = 0.215, width = 1.0, height = if (shape.rows == 4) 0.84 else 0.66)
            shape.crosswise -> SketchFrame(crosswise = true, x = 0.02, y = 0.10, width = 0.84, height = 0.60)
            else -> SketchFrame(crosswise = false, x = 0.10, y = 0.215, width = 0.74, height = 0.86)
        }
    }
}
