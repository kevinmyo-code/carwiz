package app.otto.voice

import kotlin.math.floor

internal fun SketchPen.plugCover(center: SketchPoint, frame: SketchFrame, bank: BankShape, pitch: Double) {
    val halfAlong = minOf(0.27 * pitch, 0.05)
    val half = frame.box(bank.width * frame.acrossLength * 0.30, halfAlong)
    centered(center, half, halfAlong * 0.6, SketchTone.Mid)
    centered(center, half, halfAlong * 0.45, SketchTone.Off, inset = 0.009)
    dot(center, halfAlong * 0.42, SketchTone.Mid)
}

internal fun SketchPen.oilCap(center: SketchPoint) {
    dot(center, 0.034, SketchTone.Muted)
    dot(center, 0.024, SketchTone.Off)
    stroke(center - at(0.014, 0.0), center + at(0.014, 0.0), 0.009, SketchTone.Muted)
}

internal fun SketchPen.plate(center: SketchPoint) {
    centered(center, at(0.058, 0.044), 0.014, SketchTone.Muted)
    centered(center, at(0.058, 0.044), 0.008, SketchTone.Off, inset = 0.009)
}

internal fun SketchPen.throttleBody(center: SketchPoint) {
    dot(center, THROTTLE + 0.008, SketchTone.Card)
    dot(center, THROTTLE, SketchTone.Muted)
    dot(center, THROTTLE * 0.66, SketchTone.Off)
    stroke(center - at(THROTTLE * 0.55, 0.0), center + at(THROTTLE * 0.55, 0.0), 0.008, SketchTone.Muted)
}

internal fun SketchPen.airBox(from: SketchPoint, to: SketchPoint) {
    rimmed(from, to, 0.028, SketchTone.Sunk, rim = 0.010)
    repeat(AIR_BOX_RIBS) { rib ->
        val y = from.y + 0.034 + rib * ((to.y - from.y - 0.068) / (AIR_BOX_RIBS - 1))
        stroke(at(from.x + 0.034, y), at(to.x - 0.034, y), 0.008, SketchTone.Mid)
    }
}

internal fun SketchPen.intakeBoot(points: List<SketchPoint>) {
    val path = rounded(points, 0.06)
    tube(path, BOOT, SketchTone.Muted)
    var walked = 0.0
    path.zipWithNext().forEach { (a, b) ->
        val span = b - a
        val length = span.length
        val firstFold = (floor(walked / FOLD) + 1) * FOLD - walked
        generateSequence(firstFold) { it + FOLD }.takeWhile { it <= length }.forEach { along ->
            val center = a + span * (along / length)
            val side = at(-span.y, span.x) * ((BOOT / 2 - 0.012) / length)
            stroke(center - side, center + side, 0.007, SketchTone.Muted)
        }
        walked += length
    }
}

internal fun SketchPen.chargePipe(points: List<SketchPoint>, width: Double = 0.044) {
    val path = rounded(points, 0.05)
    stroke(path, width + HOSE_HALO, SketchTone.Card)
    tube(path, width, SketchTone.Muted)
}

internal fun SketchPen.booster(center: SketchPoint, radius: Double) {
    dot(center, radius, SketchTone.Mid)
    dot(center, radius - 0.011, SketchTone.Sunk)
    dot(center, radius * 0.55, SketchTone.Mid)
    dot(center, radius * 0.55 - 0.009, SketchTone.Off)
    slab(at(center.x - 0.022, center.y - radius - 0.05), at(center.x + 0.022, center.y - radius * 0.4), 0.01, SketchTone.Mid)
}

internal fun SketchPen.purgeValve(center: SketchPoint, upright: Boolean) {
    val half = if (upright) at(0.020, 0.034) else at(0.034, 0.020)
    centered(center, half, 0.016, SketchTone.Card, inset = -0.006)
    centered(center, half, 0.012, SketchTone.Muted)
    centered(center, half * 0.45, 0.006, SketchTone.Off)
}

internal fun SketchPen.intercooler() {
    slab(at(0.12, INTERCOOLER_TOP), at(0.88, 0.140), 0.014, SketchTone.Mid)
    slab(at(0.165, 0.088), at(0.835, 0.130), 0.006, SketchTone.Off)
    repeat(INTERCOOLER_FINS) { fin ->
        val x = 0.18 + fin * (0.64 / (INTERCOOLER_FINS - 1))
        stroke(at(x, 0.094), at(x, 0.124), 0.005, SketchTone.Mid)
    }
}

internal fun SketchPen.turbocharger(center: SketchPoint) {
    dot(center, 0.062, SketchTone.Card)
    dot(center, 0.054, SketchTone.Muted)
    dot(center, 0.036, SketchTone.Off)
    repeat(TURBO_BLADES) { blade -> stroke(center, onCircle(center, 0.026, blade * 360.0 / TURBO_BLADES), 0.007, SketchTone.Muted) }
    dot(center, 0.010, SketchTone.Muted)
}

internal const val INTERCOOLER_MIDDLE = 0.109
private const val INTERCOOLER_TOP = 0.078
private const val INTERCOOLER_FINS = 30
private const val TURBO_BLADES = 6
private const val THROTTLE = 0.044
private const val AIR_BOX_RIBS = 5
private const val BOOT = 0.062
private const val FOLD = 0.027
private const val HOSE_HALO = 0.012
