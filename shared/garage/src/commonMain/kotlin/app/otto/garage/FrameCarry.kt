package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.Reading

internal fun Garage.wantsFrame(vin: Reading<Vin>, stored: List<DtcCode>): Boolean {
    val car = when (vin) {
        is Reading.Read -> carWith(vin.value)
        is Reading.NotRead -> selected?.let(::car)
    } ?: return true
    return car.scans.lastOrNull()?.reads?.frameFor(stored) == null
}

internal fun Scan.carryingFrameFrom(last: Scan?): Scan {
    val stored = (reads.stored as? Reading.Read)?.value ?: return this
    if (reads.freezeFrame != null) return this
    val carried = last?.reads?.frameFor(stored) ?: return this
    return copy(reads = reads.copy(freezeFrame = carried))
}

private fun CarScan.frameFor(codes: List<DtcCode>): Reading<FreezeFrame>? {
    val frame = freezeFrame as? Reading.Read ?: return null
    val held = frame.value as? FreezeFrame.Stored ?: return null
    if (Reading.NotRead.NotAsked in held.values.values) return null
    val savedCodes = (stored as? Reading.Read)?.value ?: return null
    return frame.takeIf { codes.isNotEmpty() && savedCodes.toSet() == codes.toSet() }
}
