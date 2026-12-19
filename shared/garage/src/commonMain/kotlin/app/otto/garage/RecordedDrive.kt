package app.otto.garage

import app.otto.model.CarId
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import kotlin.time.Instant

data class DriveSample(val secondsIn: Int, val value: Double)

data class CodeSet(val code: DtcCode, val at: Instant)

data class RecordedDrive(
    val car: CarId,
    val started: Instant,
    val ended: Instant,
    val readings: Map<LivePid, List<DriveSample>>,
    val codesSet: List<CodeSet>,
)
