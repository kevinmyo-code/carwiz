package app.otto.cartools

import app.otto.garage.ClearEnd
import app.otto.garage.ClearGate
import app.otto.garage.ClearRefusal
import app.otto.garage.ClearRun
import app.otto.garage.CodeClear
import app.otto.voice.ClearStart
import app.otto.voice.ClearOutcome
import app.otto.voice.ClearSent
import app.otto.voice.ClearStop
import app.otto.voice.LastClear

internal fun clearCheck(gate: ClearGate): ClearStart = when (gate) {
    is ClearGate.Open -> ClearStart.Ready(gate.stored.map { it.value })
    is ClearGate.Shut -> ClearStart.Stopped(stop(gate.why))
}

internal fun clearOutcome(run: ClearRun): ClearOutcome = when (run) {
    is ClearRun.Refused -> ClearOutcome.Stopped(stop(run.why))
    is ClearRun.Sent -> ClearOutcome.Sent(sent(run.clear.end))
}

internal fun lastClear(clear: CodeClear): LastClear = LastClear(clear.at, clear.before.map { it.value }, sent(clear.end))

private fun sent(end: ClearEnd): ClearSent = when (end) {
    ClearEnd.Cleared -> ClearSent.Cleared
    is ClearEnd.CameBack -> ClearSent.CameBack(end.codes.map { it.value })
    ClearEnd.Unconfirmed -> ClearSent.Unconfirmed
}

private fun stop(why: ClearRefusal): ClearStop = when (why) {
    ClearRefusal.NoAdapter -> ClearStop.NoAdapter
    ClearRefusal.NoCar -> ClearStop.NoCar
    ClearRefusal.AnotherCar -> ClearStop.AnotherCar
    ClearRefusal.CarUnknown -> ClearStop.CarUnknown
    ClearRefusal.NotAnswering -> ClearStop.NotAnswering
    ClearRefusal.NothingStored -> ClearStop.NothingStored
    ClearRefusal.Moving -> ClearStop.Moving
    ClearRefusal.SpeedUnknown -> ClearStop.SpeedUnknown
    ClearRefusal.CarRefused -> ClearStop.CarRefused
}
