package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode

sealed interface DriveAlert {
    data class NewCodes(val codes: List<NewCode>) : DriveAlert
    data class TooHigh(val limit: LiveLimit, val value: Double) : DriveAlert
}

data class NewCode(val code: DtcCode, val kind: CodeKind)
