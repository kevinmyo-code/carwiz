package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

data class ChartPoint(val x: Double, val y: Double)

data class ChartMark(val code: DtcCode, val at: Instant, val x: Double)

class DriveChart(day: DriveDay, pid: LivePid) {
    val from: Instant
    val until: Instant
    val low: Double
    val high: Double
    val lines: List<List<ChartPoint>>
    val marks: List<ChartMark>
    val ticks: List<Instant>

    init {
        require(day.drives.isNotEmpty()) { "a chart needs a drive" }
        from = day.drives.minOf(RecordedDrive::started).floorHour()
        until = maxOf(day.drives.maxOf(RecordedDrive::ended).ceilHour(), from + 1.hours)
        val values = day.drives.flatMap { it.readings[pid].orEmpty() }.map(DriveSample::value)
        low = values.minOrNull() ?: 0.0
        high = values.maxOrNull() ?: 0.0
        lines = day.drives.map { drive -> drive.readings[pid].orEmpty().map { ChartPoint(x(drive.started + it.secondsIn.seconds), y(it.value)) } }.filter { it.isNotEmpty() }
        marks = day.drives.flatMap { it.codesSet }.map { ChartMark(it.code, it.at, x(it.at)) }
        ticks = listOf(from, (from + (until - from) / 2).floorHour(), until)
    }

    private fun x(at: Instant): Double = (at - from) / (until - from)

    private fun y(value: Double): Double = if (high == low) MIDDLE else (value - low) / (high - low)

    private companion object {
        const val MIDDLE = 0.5
    }
}

private fun Instant.floorHour(): Instant = Instant.fromEpochSeconds(epochSeconds - epochSeconds.mod(HOUR_SECONDS))

private fun Instant.ceilHour(): Instant = floorHour().let { if (it == this) it else it + 1.hours }

private val HOUR_SECONDS = 1.hours.inWholeSeconds

private operator fun Duration.div(other: Duration): Double = inWholeMilliseconds.toDouble() / other.inWholeMilliseconds
