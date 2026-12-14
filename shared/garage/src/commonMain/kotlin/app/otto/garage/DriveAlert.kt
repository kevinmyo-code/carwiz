package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DtcCode

sealed interface DriveAlert {
    data class NewCodes(val codes: List<NewCode>) : DriveAlert
    data class Overheating(val celsius: Double) : DriveAlert
    data class LongTrimMoved(val bank: FuelBank, val from: Double, val to: Double) : DriveAlert
    data class TrimTotalBeyond(val bank: FuelBank, val total: Double) : DriveAlert
    data object CarWentSilent : DriveAlert
}

data class NewCode(val code: DtcCode, val kind: CodeKind)
