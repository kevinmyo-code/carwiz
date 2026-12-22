package app.otto.garage

import app.otto.model.OdometerReading
import app.otto.model.RepairKind
import app.otto.model.Vin
import app.otto.obd.BmwFaults
import app.otto.obd.DtcCode
import app.otto.obd.FreezeFrame
import app.otto.obd.Reading
import app.otto.obd.Readiness
import kotlin.time.Instant

data class ScanShare(val vin: Boolean = false, val guesses: Boolean = false)

sealed interface SharedFrame {
    data class Stored(val newest: NewestFrame) : SharedFrame

    data object NoneStored : SharedFrame

    data object NotRead : SharedFrame
}

data class OttosGuess(val codes: List<DtcCode>, val kinds: List<RepairKind>, val call: Instant)

data class SharedScan(
    val at: Instant,
    val vin: Vin?,
    val odometer: OdometerReading?,
    val codes: List<ActiveCode>,
    val codesNotRead: List<CodesNotRead>,
    val bmwEngine: Reading<BmwFaults>?,
    val frame: SharedFrame,
    val readiness: Readiness?,
    val lastClear: CodeClear?,
    val guesses: List<OttosGuess>,
)

fun SavedCar.sharedScan(share: ScanShare): SharedScan? {
    val scan = scans.lastOrNull() ?: return null
    return SharedScan(
        at = scan.at,
        vin = vin.takeIf { share.vin },
        odometer = odometerOf(scan) ?: odometers.current,
        codes = scan.reads.activeCodes(),
        codesNotRead = scan.reads.codesNotRead(),
        bmwEngine = scan.reads.bmwEngine,
        frame = frameToShare(scan),
        readiness = (scan.reads.readiness as? Reading.Read)?.value,
        lastClear = lastClear,
        guesses = if (share.guesses) lastScanGuesses() else emptyList(),
    )
}

fun SavedCar.lastScanGuesses(): List<OttosGuess> {
    val active = scans.lastOrNull()?.reads?.activeCodes().orEmpty().map { it.code }.toSet()
    return openCodedDiagnoses
        .filter { diagnosis -> diagnosis.codes.any { it in active } }
        .sortedByDescending { it.call }
        .map { OttosGuess(it.codes.sortedBy(DtcCode::value), it.kinds, it.call) }
}

private fun SavedCar.frameToShare(scan: Scan): SharedFrame {
    if ((scan.reads.freezeFrame as? Reading.Read)?.value == FreezeFrame.NoneStored) return SharedFrame.NoneStored
    val newest = if (scan.storedFrame() != null) newestFrame() else frameOfAnActiveCode(scan)
    return newest?.let(SharedFrame::Stored) ?: SharedFrame.NotRead
}

private fun SavedCar.frameOfAnActiveCode(scan: Scan): NewestFrame? = scan.reads.activeCodes()
    .mapNotNull { newestFrameFor(it.code) }
    .filter { frame -> lastClear.let { it == null || frame.readAt > it.at } }
    .maxByOrNull { it.readAt }
