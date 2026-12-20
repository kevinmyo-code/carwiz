package app.otto.cartools

import app.otto.garage.CallRead
import app.otto.model.Units
import app.otto.obd.CodeMeaning
import app.otto.obd.CodeMeanings
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.voice.FrameValue
import app.otto.voice.Measured
import app.otto.voice.StoredFrame

fun storedFrame(read: CallRead<FreezeFrame>, units: Units, make: String?): StoredFrame = read.answered(StoredFrame::Unavailable) { frame ->
    when (frame) {
        FreezeFrame.NoneStored -> StoredFrame.NoneStored
        is FreezeFrame.Stored -> storedFrame(frame, units, make)
    }
}

fun storedFrame(frame: FreezeFrame.Stored, units: Units, make: String?) = StoredFrame.Frame(
    code = frame.code.value,
    meaning = when (val meaning = CodeMeanings.of(frame.code, make)) {
        is CodeMeaning.Known -> meaning.text
        is CodeMeaning.MakerKnown -> makerListed(meaning)
        is CodeMeaning.MakerSpecific, CodeMeaning.Unknown -> null
    },
    values = frame.values.entries.sortedBy { it.key.saidOrder }.map { (pid, reading) -> frameValue(frame, pid, reading, units) },
    notInFrame = LivePid.entries.filter { it !in frame.values }.map { it.labelIn(frame.oxygenSensors) },
)

internal fun frameValue(frame: FreezeFrame.Stored, pid: LivePid, reading: Reading<Double>, units: Units): FrameValue {
    val shown = pid.unit.shownIn(units)
    return FrameValue(pid.labelIn(frame.oxygenSensors), shown.symbol, shown.decimals, measured(reading, shown::of), shown.signed)
}

private val SAID_FIRST = listOf(LivePid.EngineSpeed, LivePid.VehicleSpeed, LivePid.EngineLoad, LivePid.CoolantTemperature)

private val LivePid.saidOrder: Int
    get() = orderAfter(SAID_FIRST)

internal fun LivePid.orderAfter(first: List<LivePid>): Int = first.indexOf(this).takeIf { it >= 0 } ?: (first.size + ordinal)

private fun measured(reading: Reading<Double>, shown: (Double) -> Double): Measured = when (reading) {
    is Reading.Read -> Measured.Value(shown(reading.value))
    is Reading.NotRead -> Measured.Failed(reason(reading))
}
