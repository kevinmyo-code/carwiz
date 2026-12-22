package app.otto.garage

import app.otto.obd.CarScan
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.Reading

internal sealed interface FrameFinding {
    data class StoredBy(val code: DtcCode) : FrameFinding
    data object NoneStored : FrameFinding
    data object NotRead : FrameFinding
}

internal data class ScanFindings(val reads: CarScan, val frame: FrameFinding?)

internal fun CarScan.findings() = ScanFindings(copy(odometer = null, freezeFrame = null, outside = null, kilometresCounted = null), freezeFrame?.finding())

private fun Reading<FreezeFrame>.finding(): FrameFinding = when (this) {
    is Reading.NotRead -> FrameFinding.NotRead
    is Reading.Read -> when (val frame = value) {
        FreezeFrame.NoneStored -> FrameFinding.NoneStored
        is FreezeFrame.Stored -> FrameFinding.StoredBy(frame.code)
    }
}
