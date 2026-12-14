package app.otto.garage

import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.Reading

fun SavedCar.frameWhenSet(code: DtcCode): FreezeFrame.Stored? = scans.asReversed().firstNotNullOfOrNull { scan ->
    ((scan.reads.freezeFrame as? Reading.Read)?.value as? FreezeFrame.Stored)?.takeIf { it.code == code }
}
