package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.DriveLimits
import app.otto.garage.FuelBank
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.frameRange
import app.otto.garage.playbook.STILL_WARMING_RISE_CELSIUS
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.LiveUnit
import app.otto.obd.Reading
import app.otto.voice.GaugeMeaning
import app.otto.voice.JudgedReading
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val COLD_FOR = 2.minutes
private val TRIM_OVER = 30.seconds
private val TRIMS = FuelBank.entries.flatMap { listOf(it.shortTerm, it.longTerm) }
private val WIDEBAND_SENSORS = LivePid.entries.filter { it.unit == LiveUnit.Lambda }

private data class ReadValue(val at: ComparableTimeMark, val value: Double)

private data class ValueToJudge(val value: Double, val averaged: Boolean)

internal fun CallLive.judged(car: CarDetails, units: Units): Map<LivePid, JudgedReading> {
    val shown = if (status is LiveStatus.Sampling) samples else samples.mapValues { (_, all) -> all.dropLastWhile { it.reading is Reading.NotRead } }
    val newest = shown.mapNotNull { (pid, all) -> all.lastOrNull()?.let { pid to it.reading } }.toMap()
    val lastOffAt = shown[LivePid.EngineSpeed].orEmpty().mapNotNull(::readValue).lastOrNull { it.value == 0.0 }?.at
    return newest.filterValues { it is Reading.Read }.keys.mapNotNull { pid ->
        val normal = pid.frameRange(car.make).normalFor(newest, car.fuel)
        val read = shown.getValue(pid).mapNotNull(::readValue)
        val toJudge = valueToJudge(pid, read)
        val sinceStart = read.filter { lastOffAt == null || it.at > lastOffAt }
        meaning(pid, toJudge.value, sinceStart, normal, engineOff = newest[LivePid.EngineSpeed] == Reading.Read(0.0))
            ?.let { pid to JudgedReading(it, pid.unit.shownIn(units).of(toJudge.value), toJudge.averaged) }
    }.toMap()
}

private fun readValue(sample: LiveSample): ReadValue? = (sample.reading as? Reading.Read)?.let { ReadValue(sample.at, it.value) }

private fun valueToJudge(pid: LivePid, read: List<ReadValue>): ValueToJudge {
    val newest = read.last()
    if (pid !in TRIMS) return ValueToJudge(newest.value, averaged = false)
    return ValueToJudge(read.filter { it.at >= newest.at - TRIM_OVER }.map { it.value }.average(), averaged = true)
}

private fun meaning(pid: LivePid, value: Double, sinceStart: List<ReadValue>, normal: ClosedFloatingPointRange<Double>?, engineOff: Boolean): GaugeMeaning? = when (pid) {
    LivePid.CoolantTemperature -> normal?.let { coolant(value, sinceStart, it, engineOff) }
    in TRIMS -> normal?.let { comparedWith(it, value, below = GaugeMeaning.CuttingFuel, above = GaugeMeaning.AddingFuel) }
    LivePid.EngineLoad, LivePid.MassAirFlow, LivePid.TimingAdvance ->
        normal?.let { comparedWith(it, value, below = GaugeMeaning.LowForAnIdle, above = GaugeMeaning.HighForAnIdle) }
    in WIDEBAND_SENSORS -> normal?.let { comparedWith(it, value, below = GaugeMeaning.RichForAnIdle, above = GaugeMeaning.LeanForAnIdle) }
    LivePid.EngineSpeed -> engineSpeed(value, normal)
    LivePid.VehicleSpeed -> if (value > 0) GaugeMeaning.Moving else GaugeMeaning.Standing
    else -> null
}

private fun coolant(celsius: Double, sinceStart: List<ReadValue>, normal: ClosedFloatingPointRange<Double>, engineOff: Boolean): GaugeMeaning = when {
    celsius >= DriveLimits.HOT_FROM_CELSIUS -> GaugeMeaning.Overheating
    celsius > normal.endInclusive -> GaugeMeaning.AboveNormal
    celsius >= normal.start -> GaugeMeaning.Normal
    engineOff -> GaugeMeaning.Cool
    sinceStart.isEmpty() -> GaugeMeaning.BelowNormal
    celsius - sinceStart.first().value >= STILL_WARMING_RISE_CELSIUS -> GaugeMeaning.WarmingUp
    sinceStart.last().at - sinceStart.first().at < COLD_FOR -> GaugeMeaning.BelowNormal
    else -> GaugeMeaning.NotWarmingUp
}

private fun comparedWith(normal: ClosedFloatingPointRange<Double>, value: Double, below: GaugeMeaning, above: GaugeMeaning): GaugeMeaning = when {
    value < normal.start -> below
    value > normal.endInclusive -> above
    else -> GaugeMeaning.Normal
}

private fun engineSpeed(rpm: Double, normal: ClosedFloatingPointRange<Double>?): GaugeMeaning = when {
    rpm == 0.0 -> GaugeMeaning.EngineOff
    normal == null -> GaugeMeaning.EngineRunning
    rpm > normal.endInclusive -> GaugeMeaning.FasterThanAnIdle
    rpm < normal.start -> GaugeMeaning.IdlesSlowly
    else -> GaugeMeaning.IdlesNormally
}
