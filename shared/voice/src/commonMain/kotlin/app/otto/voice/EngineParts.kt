package app.otto.voice

internal class EngineParts(private val pen: SketchPen, private val frame: SketchFrame, private val shape: EngineShape, private val rowsFrom: Double, private val rowsTo: Double) {
    val pitch: Double = frame.alongLength * (rowsTo - rowsFrom) / shape.rows

    fun along(row: Int): Double = rowsFrom + (row + 0.5) / shape.rows * (rowsTo - rowsFrom)

    fun seat(bank: BankShape, row: Int): SketchPoint = frame.at(bank.middle, along(row))

    fun engine() {
        belts()
        runners()
        plenum()
        if (shape.plan.crossflow) exhaustPorts()
        shape.banks.forEach(::head)
    }

    private fun belts() {
        val (from, to) = if (shape.vee) VEE_BELTS else shape.banks.single().let { it.from to it.to }
        if (shape.vee) pen.slab(frame.at(shape.banks.last().from + 0.03, -0.045), frame.at(shape.banks.first().to - 0.03, 0.05), 0.02, SketchTone.Mid)
        val width = to - from
        pen.slab(frame.at(from + 0.16 * width, -0.115), frame.at(to - 0.16 * width, -0.082), 0.008, SketchTone.Muted)
        repeat(3) { rib ->
            val along = -0.107 + rib * 0.0085
            pen.stroke(frame.at(from + 0.18 * width, along), frame.at(to - 0.18 * width, along), 0.002, SketchTone.Mid)
        }
        pen.slab(frame.at(from + 0.4 * width, -0.084), frame.at(to - 0.4 * width, -0.03), 0.006, SketchTone.Mid)
        pen.slab(frame.at(from + 0.04 * width, -0.042), frame.at(to - 0.04 * width, 0.05), 0.02, SketchTone.Mid)
    }

    private fun runners() {
        val width = RUNNER_SHARE * minOf(pitch, WIDEST_RUNNER)
        shape.banks.forEach { bank ->
            val from = if (bank.outward > 0) shape.plenum.endInclusive - 0.045 else shape.plenum.start + 0.045
            val to = if (bank.outward > 0) bank.from + 0.02 else bank.to - 0.02
            repeat(shape.rows) { row -> pen.tube(listOf(frame.at(from, along(row)), frame.at(to, along(row))), width, SketchTone.Mid) }
        }
    }

    private fun plenum() {
        val from = shape.plenum.start
        val to = shape.plenum.endInclusive
        pen.rimmed(frame.at(from, 0.03), frame.at(to, 0.97), 0.034, SketchTone.Off)
        val ribs = shape.rows * 2
        for (rib in 1 until ribs) {
            val along = rib.toDouble() / ribs
            pen.stroke(frame.at(from + RIB_INSET * (to - from), along), frame.at(to - RIB_INSET * (to - from), along), 0.007, SketchTone.Mid)
        }
    }

    private fun exhaustPorts() = shape.banks.forEach { bank ->
        val (from, to) = if (bank.outward > 0) bank.to - 0.01 to bank.to + 0.042 else bank.from - 0.032 to bank.from + 0.01
        val half = 0.16 / shape.rows
        repeat(shape.rows) { row -> pen.slab(frame.at(from, along(row) - half), frame.at(to, along(row) + half), 0.01, SketchTone.Mid) }
    }

    private fun head(bank: BankShape) {
        pen.rimmed(frame.at(bank.from, 0.0), frame.at(bank.to, 1.0), 0.034, SketchTone.Sunk)
        for (bolt in 0..shape.rows) {
            val along = (bolt.toDouble() / shape.rows).coerceIn(0.035, 0.965)
            listOf(bank.from + BOLT_INSET, bank.to - BOLT_INSET).forEach { across ->
                pen.dot(frame.at(across, along), 0.0105, SketchTone.Mid)
                pen.dot(frame.at(across, along), 0.0045, SketchTone.Card)
            }
        }
    }

    companion object {
        private val VEE_BELTS = 0.36 to 0.64
        private const val RUNNER_SHARE = 0.38
        private const val WIDEST_RUNNER = 0.18
        private const val RIB_INSET = 0.3
        private const val BOLT_INSET = 0.032
    }
}

internal fun SketchPen.carNose() {
    slab(at(0.0, 0.0), at(1.0, NOSE_HEIGHT), NOSE_HEIGHT / 2, SketchTone.Off)
    repeat(GRILLE_BARS) { bar ->
        val x = 0.035 + bar * (0.93 / (GRILLE_BARS - 1))
        if (x !in NOSE_WORDS) stroke(at(x, 0.018), at(x, 0.044), 0.006, SketchTone.Mid)
    }
    label(at(0.5, NOSE_HEIGHT / 2), "Front of the car", 0.038, SketchTone.Muted)
}

internal const val NOSE_HEIGHT = 0.062
private const val GRILLE_BARS = 34
private val NOSE_WORDS = 0.32..0.68
