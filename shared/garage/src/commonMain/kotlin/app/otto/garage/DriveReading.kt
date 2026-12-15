package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.LivePid

sealed interface DriveReading {
    data class Codes(val found: Map<CodeKind, List<DtcCode>>) : DriveReading
    data class Live(val values: Map<LivePid, Double>) : DriveReading
    data object NoAnswer : DriveReading
}
