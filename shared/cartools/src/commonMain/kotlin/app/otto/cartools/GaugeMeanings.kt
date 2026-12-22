package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.DriveLimits
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.garage.frameRange
import app.otto.garage.playbook.STILL_WARMING_RISE_CELSIUS
import app.otto.model.CarDetails
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.voice.GaugeMeaning
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val COLD_FOR = 2.minutes
private val TRIM_OVER = 30.seconds

private data class ReadValue(val at: ComparableTimeMark, val value: Double)

internal fun CallLive.meanings(car: CarDetails): Map<LivePid, GaugeMeaning> {
    val shown = if (status is LiveStatus.Sampling) samples else samples.mapValues { (_, all) -> all.dropLastWhile { it.reading is Reading.NotRead } }
    val newest = shown.mapNotNull { (pid, all) -> all.lastOrNull()?.let { pid to it.reading } }.toMap()
    return newest.filterValues { it is Reading.Read }.keys.mapNotNull { pid ->
        val normal = pid.frameRange(car.make).normalFor(newest, car.fuel)
        meaning(pid, shown.getValue(pid).mapNotNull(::readValue), normal, engineOff = newest[LivePid.EngineSpeed] == Reading.Read(0.0))?.let { pid to it }
    }.toMap()
}

private fun readValue(sample: LiveSample): ReadValue? = (sample.reading as? Reading.Read)?.let { ReadValue(sample.at, it.value) }

private fun meaning(pid: LivePid, read: List<ReadValue>, normal: ClosedFloatingPointRange<Double>?, engineOff: Boolean): GaugeMeaning? = when (pid) {
    LivePid.CoolantTemperature -> normal?.let { coolant(read, it, engineOff) }
    LivePid.ShortTermFuelTrimBank1, LivePid.LongTermFuelTrimBank1,
    LivePid.ShortTermFuelTrimBank2, LivePid.LongTermFuelTrimBank2,
    -> normal?.let { fuelTrim(read, it) }
    LivePid.EngineSpeed -> engineSpeed(read.last().value, normal)
    LivePid.VehicleSpeed -> if (read.last().value > 0) GaugeMeaning.Moving else GaugeMeaning.Standing
    else -> null
}

private fun coolant(read: List<ReadValue>, normal: ClosedFloatingPointRange<Double>, engineOff: Boolean): GaugeMeaning {
    val oldest = read.first()
    val newest = read.last()
    return when {
        newest.value >= DriveLimits.HOT_FROM_CELSIUS -> GaugeMeaning.Overheating
        newest.value > normal.endInclusive -> GaugeMeaning.AboveNormal
        newest.value >= normal.start -> GaugeMeaning.Normal
        engineOff -> GaugeMeaning.Cool
        newest.value - oldest.value >= STILL_WARMING_RISE_CELSIUS -> GaugeMeaning.WarmingUp
        newest.at - oldest.at < COLD_FOR -> GaugeMeaning.BelowNormal
        else -> GaugeMeaning.NotWarmingUp
    }
}

private fun fuelTrim(read: List<ReadValue>, normal: ClosedFloatingPointRange<Double>): GaugeMeaning {
    val since = read.last().at - TRIM_OVER
    val mean = read.filter { it.at >= since }.map { it.value }.average()
    return when {
        mean > normal.endInclusive -> GaugeMeaning.AddingFuel
        mean < normal.start -> GaugeMeaning.CuttingFuel
        else -> GaugeMeaning.Normal
    }
}

private fun engineSpeed(rpm: Double, normal: ClosedFloatingPointRange<Double>?): GaugeMeaning = when {
    rpm == 0.0 -> GaugeMeaning.EngineOff
    normal == null || rpm > normal.endInclusive -> GaugeMeaning.EngineRunning
    rpm < normal.start -> GaugeMeaning.IdlesSlowly
    else -> GaugeMeaning.IdlesNormally
}
