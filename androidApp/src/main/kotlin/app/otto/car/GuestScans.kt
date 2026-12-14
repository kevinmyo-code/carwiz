package app.otto.car

import app.otto.garage.Scan
import app.otto.garage.VinDecode
import app.otto.model.Units
import app.otto.obd.FreezeFrame
import app.otto.obd.Reading
import app.otto.voice.GuestScan
import app.otto.voice.StoredFrame

fun guestScan(scan: Scan, decode: VinDecode?, units: Units) = GuestScan(
    at = scan.at,
    decoded = (decode as? VinDecode.Decoded)?.details,
    codes = scan.reads.codesForOtto(),
    notRead = scan.reads.notRead(),
    frame = frameOf(scan.reads.freezeFrame, units),
)

private fun frameOf(read: Reading<FreezeFrame>?, units: Units): StoredFrame = when (read) {
    null -> StoredFrame.Unavailable(NOT_ASKED)
    is Reading.NotRead -> StoredFrame.Unavailable(reason(read))
    is Reading.Read -> when (val frame = read.value) {
        FreezeFrame.NoneStored -> StoredFrame.NoneStored
        is FreezeFrame.Stored -> storedFrame(frame, units)
    }
}

private const val NOT_ASKED = "the scan did not read the freeze frame"
