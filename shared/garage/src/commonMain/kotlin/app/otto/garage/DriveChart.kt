package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

data class ChartPoint(val x: Double, val y: Double)

data class ChartMark(val code: DtcCode, val at: Instant, val x: Double)

class DriveChart(day: DriveDay, pid: LivePid) {
    private val spans: List<ChartSpan>
    val lines: List<List<ChartPoint>>
    val marks: List<ChartMark>
    val ticks: List<Instant>

    init {
        require(day.drives.isNotEmpty()) { "a chart needs a drive" }
        spans = spansOf(day.drives)
        val scale = ChartScale(day.drives.flatMap { it.readings[pid].orEmpty() }.map(DriveSample::value), pid.unit)
        lines = spans.map { span -> span.drive.readings[pid].orEmpty().map { ChartPoint(span.x(it.secondsIn), scale.y(it.value)) } }.filter { it.isNotEmpty() }
        marks = spans.flatMap { span -> span.drive.codesSet.map { ChartMark(it.code, it.at, span.x(((it.at - span.drive.started).inWholeSeconds).toInt())) } }
        ticks = listOf(spans.first().drive.started, timeAtMiddle(), spans.last().drive.ended)
    }

    private fun timeAtMiddle(): Instant {
        val span = spans.firstOrNull { it.until > MIDDLE } ?: spans.last()
        if (span.from >= MIDDLE) return span.drive.started
        return span.drive.started + span.length * ((MIDDLE - span.from) / (span.until - span.from))
    }

    private class ChartSpan(val drive: RecordedDrive, val from: Double, val until: Double) {
        val length: Duration = maxOf(drive.ended - drive.started, SHORTEST_DRIVE)

        fun x(secondsIn: Int): Double = from + (until - from) * (secondsIn.toDouble() / length.inWholeSeconds).coerceIn(0.0, 1.0)
    }

    private companion object {
        const val MIDDLE = 0.5
        const val GAP = 0.04
        val SHORTEST_DRIVE = 1.minutes

        fun spansOf(drives: List<RecordedDrive>): List<ChartSpan> {
            val lengths = drives.map { maxOf(it.ended - it.started, SHORTEST_DRIVE) }
            val total = lengths.fold(Duration.ZERO, Duration::plus)
            val drawn = 1 - GAP * (drives.size - 1)
            var from = 0.0
            return drives.zip(lengths) { drive, length ->
                val width = drawn * (length / total)
                ChartSpan(drive, from, from + width).also { from += width + GAP }
            }
        }
    }
}
