package app.otto.voice

object StepPictogram {
    const val TACH_TOP_RPM = 8000
    const val DIAL_FROM_DEGREES = 135.0
    const val DIAL_SWEEP_DEGREES = 270.0

    fun of(step: TestStep): Sketch = Sketch(
        1.0,
        when (step) {
            is TestStep.WarmUp -> thermometer()
            is TestStep.DriveFirst -> road()
            is TestStep.Idle -> dial(0.0, rpm(step.belowRpm), rpm(step.belowRpm) * IDLE_NEEDLE, TACH_TICKS)
            is TestStep.ParkedRev -> rpmBand(step.fromRpm, step.toRpm)
            is TestStep.Steady -> rpmBand(step.fromRpm, step.toRpm)
            is TestStep.Cruise -> dial(CRUISE_FLOOR, 1.0, CRUISE_NEEDLE, SPEED_TICKS)
        },
    )

    fun needleDegrees(share: Double): Double = DIAL_FROM_DEGREES + DIAL_SWEEP_DEGREES * share.coerceIn(0.0, 1.0)

    private fun rpm(rpm: Int): Double = rpm.toDouble() / TACH_TOP_RPM

    private fun rpmBand(from: Int, to: Int): List<SketchMark> = dial(rpm(from), rpm(to), (rpm(from) + rpm(to)) / 2, TACH_TICKS)

    private fun dial(from: Double, to: Double, needle: Double, ticks: Int): List<SketchMark> = buildList {
        add(arc(DIAL_CENTER, DIAL_RADIUS, DIAL_FROM_DEGREES, DIAL_SWEEP_DEGREES, TRACK, SketchTone.Off))
        add(arc(DIAL_CENTER, DIAL_RADIUS, needleDegrees(from), DIAL_SWEEP_DEGREES * (to - from).coerceAtLeast(0.0), TRACK, SketchTone.Ink))
        (0..ticks).forEach { tick ->
            val degrees = needleDegrees(tick.toDouble() / ticks)
            add(line(onCircle(DIAL_CENTER, TICK_FROM, degrees), onCircle(DIAL_CENTER, TICK_TO, degrees), width = TICK, tone = SketchTone.Muted))
        }
        add(line(DIAL_CENTER, onCircle(DIAL_CENTER, NEEDLE_LENGTH, needleDegrees(needle)), width = NEEDLE, tone = SketchTone.Ink))
        add(SketchMark.Dot(DIAL_CENTER, HUB, SketchTone.Ink))
    }

    private fun thermometer(): List<SketchMark> = listOf(
        SketchMark.Slab(at(0.41, 0.08), at(0.59, 0.74), 0.09, SketchTone.Off),
        SketchMark.Slab(at(0.45, 0.30), at(0.55, 0.74), 0.05, SketchTone.Ink),
        SketchMark.Dot(at(0.50, 0.78), 0.15, SketchTone.Ink),
        line(at(0.26, 0.30), at(0.37, 0.30), width = TICK * 1.6, tone = SketchTone.Ink),
        line(at(0.65, 0.20), at(0.76, 0.20), width = TICK, tone = SketchTone.Muted),
        line(at(0.65, 0.36), at(0.76, 0.36), width = TICK, tone = SketchTone.Muted),
        line(at(0.65, 0.52), at(0.76, 0.52), width = TICK, tone = SketchTone.Muted),
    )

    private fun road(): List<SketchMark> = listOf(
        line(at(0.10, 0.94), at(0.40, 0.08), width = 0.08, tone = SketchTone.Ink),
        line(at(0.90, 0.94), at(0.60, 0.08), width = 0.08, tone = SketchTone.Ink),
        line(at(0.50, 0.92), at(0.50, 0.72), width = 0.06, tone = SketchTone.Muted),
        line(at(0.50, 0.58), at(0.50, 0.44), width = 0.05, tone = SketchTone.Muted),
        line(at(0.50, 0.33), at(0.50, 0.24), width = 0.04, tone = SketchTone.Muted),
        line(at(0.50, 0.16), at(0.50, 0.11), width = 0.03, tone = SketchTone.Muted),
    )

    private val DIAL_CENTER = at(0.5, 0.54)
    private const val DIAL_RADIUS = 0.40
    private const val TRACK = 0.10
    private const val TICK_FROM = 0.22
    private const val TICK_TO = 0.29
    private const val TICK = 0.035
    private const val NEEDLE = 0.06
    private const val NEEDLE_LENGTH = 0.33
    private const val HUB = 0.07
    private const val TACH_TICKS = 8
    private const val SPEED_TICKS = 6
    private const val IDLE_NEEDLE = 0.8
    private const val CRUISE_FLOOR = 0.5
    private const val CRUISE_NEEDLE = 0.62
}
