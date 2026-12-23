package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.LiveSample
import app.otto.garage.LiveStatus
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.obd.Reading
import app.otto.obd.ShownUnit
import app.otto.voice.AdapterReads
import app.otto.voice.LivePoint
import app.otto.voice.LiveSeries
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import kotlin.time.ComparableTimeMark

fun liveWindow(live: CallLive, at: ComparableTimeMark, units: Units, car: CarDetails): LiveWindow {
    val judged = live.judged(car, units)
    return LiveWindow(
        at = at,
        state = state(live.status, live.oxygenSensors),
        series = live.samples.entries.sortedBy { it.key.ordinal }.map { (pid, samples) ->
            val shown = pid.unit.shownIn(units)
            LiveSeries(pid.labelIn(live.oxygenSensors), shown.symbol, shown.decimals, samples.map { point(it, shown) }, shown.signed, judged[pid])
        },
        sweepTook = live.sweepTook,
    )
}

fun LiveWindow.unlessHeldBack(reads: AdapterReads?): LiveWindow = when (reads) {
    null, AdapterReads.ThisCar, AdapterReads.NoVin, AdapterReads.NewCar -> this
    AdapterReads.NotReadYet -> LiveWindow(at, if (state is LiveState.Sampling) LiveState.Starting else state, emptyList())
    is AdapterReads.AnotherCar -> LiveWindow(at, LiveState.InAnotherCar(reads), emptyList())
}

private fun state(status: LiveStatus, oxygenSensors: OxygenSensorLayout): LiveState = when (status) {
    LiveStatus.Off, LiveStatus.Asking -> LiveState.Starting
    LiveStatus.NoAdapter -> LiveState.NoAdapter
    is LiveStatus.CarSilent -> LiveState.CarSilent(silentReason(status.reason))
    LiveStatus.NothingSupported -> LiveState.NothingSupported
    is LiveStatus.Sampling -> LiveState.Sampling(labelsMissingFrom(status.supported, oxygenSensors))
}

internal fun labelsMissingFrom(held: Set<LivePid>, oxygenSensors: OxygenSensorLayout): List<String> {
    val (present, missing) = LivePid.entries.partition { it in held }
    return missing.map { it.labelIn(oxygenSensors) }.distinct() - present.map { it.labelIn(oxygenSensors) }.toSet()
}

private fun point(sample: LiveSample, shown: ShownUnit): LivePoint = when (val reading = sample.reading) {
    is Reading.Read -> LivePoint.Value(sample.at, shown.of(reading.value))
    is Reading.NotRead -> LivePoint.Failed(sample.at, reason(reading))
}

internal fun silentReason(notRead: Reading.NotRead): String =
    if (notRead == Reading.NotRead.NoData) "the adapter answered, but the car's computer did not" else reason(notRead)

internal fun reason(notRead: Reading.NotRead): String = when (notRead) {
    Reading.NotRead.NoData -> "the car's computer did not answer that request; it may not support it"
    Reading.NotRead.Rejected -> "the adapter rejected the request"
    Reading.NotRead.TimedOut -> "timed out"
    Reading.NotRead.Garbled -> "garbled reply"
    Reading.NotRead.ProtocolUnknown -> "protocol unknown"
    Reading.NotRead.NotAsked -> "not asked"
    is Reading.NotRead.AdapterError -> "adapter error ${notRead.message}"
}
