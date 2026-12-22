package app.otto.cartools

import app.otto.garage.DriveRecorder
import app.otto.garage.FrameCondition
import app.otto.garage.FrameRange
import app.otto.garage.NewestFrame
import app.otto.garage.SavedCar
import app.otto.garage.condition
import app.otto.garage.frameRange
import app.otto.garage.newestFrameFor
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.voice.FrameValue
import kotlin.time.Instant

sealed interface FrameLookup {
    data class Saved(val sheet: FrameSheet) : FrameLookup

    data object NoneForCode : FrameLookup

    data object NotRead : FrameLookup
}

data class FrameSheet(val readAt: Instant, val condition: FrameCondition, val rows: List<FrameRow>, val trendReading: LivePid?)

data class FrameRow(val value: FrameValue, val bar: FrameBar?)

data class FrameBar(val dot: Double, val normal: FrameNormal?)

data class FrameNormal(val from: Double, val to: Double, val verdict: FrameVerdict)

enum class FrameVerdict { InRange, High, Low }

fun SavedCar.frameFor(code: DtcCode, units: Units): FrameLookup {
    newestFrameFor(code)?.let { return FrameLookup.Saved(frameSheet(it, details.make, units)) }
    return if (scans.lastOrNull()?.reads?.freezeFrame is Reading.Read) FrameLookup.NoneForCode else FrameLookup.NotRead
}

private val SHOWN_FIRST = listOf(
    LivePid.LongTermFuelTrimBank1,
    LivePid.LongTermFuelTrimBank2,
    LivePid.ShortTermFuelTrimBank1,
    LivePid.ShortTermFuelTrimBank2,
    LivePid.CoolantTemperature,
    LivePid.EngineSpeed,
    LivePid.EngineLoad,
    LivePid.MassAirFlow,
    LivePid.VehicleSpeed,
)

private fun frameSheet(newest: NewestFrame, make: String?, units: Units): FrameSheet {
    val frame = newest.frame
    val condition = frame.condition
    val rows = frame.values.entries.sortedBy { it.key.orderAfter(SHOWN_FIRST) }.map { (pid, reading) ->
        pid to FrameRow(frameValue(frame, pid, reading, units), (reading as? Reading.Read)?.let { bar(pid.frameRange(make), it.value, condition) })
    }
    return FrameSheet(newest.readAt, condition, rows.map { it.second }, trendReading(rows))
}

private val OUT_OF_RANGE = setOf(FrameVerdict.High, FrameVerdict.Low)

private fun trendReading(rows: List<Pair<LivePid, FrameRow>>): LivePid? {
    val recorded = rows.filter { it.first in DriveRecorder.RECORDED }
    return (recorded.firstOrNull { it.second.bar?.normal?.verdict in OUT_OF_RANGE } ?: recorded.firstOrNull())?.first
}

private fun bar(range: FrameRange, value: Double, condition: FrameCondition): FrameBar {
    val scale = range.scale
    val fraction = { at: Double -> ((at - scale.start) / (scale.endInclusive - scale.start)).coerceIn(0.0, 1.0) }
    val normal = range.normalAt(condition)?.let { FrameNormal(fraction(it.start), fraction(it.endInclusive), verdict(value, it)) }
    return FrameBar(fraction(value), normal)
}

private fun verdict(value: Double, normal: ClosedFloatingPointRange<Double>): FrameVerdict = when {
    value > normal.endInclusive -> FrameVerdict.High
    value < normal.start -> FrameVerdict.Low
    else -> FrameVerdict.InRange
}
