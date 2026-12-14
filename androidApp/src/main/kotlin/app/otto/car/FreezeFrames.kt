package app.otto.car

import app.otto.garage.CallRead
import app.otto.model.Units
import app.otto.obd.CodeMeaning
import app.otto.obd.FreezeFrame
import app.otto.obd.LivePid
import app.otto.obd.Reading
import app.otto.obd.SaeCodeMeanings
import app.otto.voice.FrameValue
import app.otto.voice.Measured
import app.otto.voice.StoredFrame

fun storedFrame(read: CallRead<FreezeFrame>, units: Units): StoredFrame = read.answered(StoredFrame::Unavailable) { frame ->
    when (frame) {
        FreezeFrame.NoneStored -> StoredFrame.NoneStored
        is FreezeFrame.Stored -> frame(frame, units)
    }
}

private val SET_AT_VITALS = listOf(LivePid.EngineSpeed, LivePid.VehicleSpeed, LivePid.CoolantTemperature)

internal fun vitalsWhenSet(frame: FreezeFrame.Stored, units: Units): List<FrameValue> =
    SET_AT_VITALS.mapNotNull { pid -> (frame.values[pid] as? Reading.Read)?.let { frameValue(frame, pid, it, units) } }

private fun frame(frame: FreezeFrame.Stored, units: Units) = StoredFrame.Frame(
    code = frame.code.value,
    meaning = (SaeCodeMeanings.of(frame.code) as? CodeMeaning.Known)?.text,
    values = frame.values.entries.sortedBy { it.key.ordinal }.map { (pid, reading) -> frameValue(frame, pid, reading, units) },
    notInFrame = LivePid.entries.filter { it !in frame.values }.map { it.labelIn(frame.oxygenSensors) },
)

private fun frameValue(frame: FreezeFrame.Stored, pid: LivePid, reading: Reading<Double>, units: Units): FrameValue {
    val shown = pid.unit.shownIn(units)
    return FrameValue(pid.labelIn(frame.oxygenSensors), shown.symbol, shown.decimals, measured(reading, shown::of), shown.signed)
}

private fun measured(reading: Reading<Double>, shown: (Double) -> Double): Measured = when (reading) {
    is Reading.Read -> Measured.Value(shown(reading.value))
    is Reading.NotRead -> Measured.Failed(reason(reading))
}
