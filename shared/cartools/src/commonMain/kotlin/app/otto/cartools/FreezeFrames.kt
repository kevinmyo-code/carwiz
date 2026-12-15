package app.otto.cartools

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
        is FreezeFrame.Stored -> storedFrame(frame, units)
    }
}

fun storedFrame(frame: FreezeFrame.Stored, units: Units) = StoredFrame.Frame(
    code = frame.code.value,
    meaning = (SaeCodeMeanings.of(frame.code) as? CodeMeaning.Known)?.text,
    values = frame.values.entries.sortedBy { it.key.saidOrder }.map { (pid, reading) ->
        val shown = pid.unit.shownIn(units)
        FrameValue(pid.labelIn(frame.oxygenSensors), shown.symbol, shown.decimals, measured(reading, shown::of), shown.signed)
    },
    notInFrame = LivePid.entries.filter { it !in frame.values }.map { it.labelIn(frame.oxygenSensors) },
)

private val SAID_FIRST = listOf(LivePid.EngineSpeed, LivePid.VehicleSpeed, LivePid.EngineLoad, LivePid.CoolantTemperature)

private val LivePid.saidOrder: Int
    get() = SAID_FIRST.indexOf(this).takeIf { it >= 0 } ?: (SAID_FIRST.size + ordinal)

private fun measured(reading: Reading<Double>, shown: (Double) -> Double): Measured = when (reading) {
    is Reading.Read -> Measured.Value(shown(reading.value))
    is Reading.NotRead -> Measured.Failed(reason(reading))
}
