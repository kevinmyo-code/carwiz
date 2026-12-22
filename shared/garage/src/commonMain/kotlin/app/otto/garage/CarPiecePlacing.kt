package app.otto.garage

import app.otto.model.CriticalDetail
import app.otto.model.known
import kotlin.time.Instant

internal fun SavedCar.placing(pieces: List<CarPiece>): SavedCar {
    val placed = pieces.fold(this, SavedCar::placing)
    return placed.copy(
        notKnown = placed.notKnown - placed.answeredSince(),
        maintenance = placed.maintenance.holding(pieces.filterIsInstance<CarPiece.Logged>().associate { it.entry to it.copies }),
        scans = if (pieces.any { it is CarPiece.Scanned }) placed.scans.sortedBy(Scan::at).takeLast(SavedCar.SCANS_KEPT) else scans,
        diagnoses = if (pieces.any { it is CarPiece.Diagnosed }) placed.diagnoses.sortedBy(Diagnosis::call).takeLast(Diagnosis.MOST_PER_CAR) else diagnoses,
    )
}

private fun SavedCar.placing(piece: CarPiece): SavedCar = when (piece) {
    is CarPiece.Identity -> copy(vin = piece.vin, decode = decode.takeIf { vin == piece.vin })
    is CarPiece.Named -> named(piece.name, piece.byOtto)
    is CarPiece.Told -> copy(told = piece.field.copied(piece.details, told))
    is CarPiece.NotKnown -> copy(notKnown = notKnown + (piece.detail to piece.at))
    is CarPiece.Odometer -> copy(odometers = piece.readings)
    is CarPiece.Interval -> copy(maintenance = maintenance.copy(intervals = maintenance.intervals + (piece.item to piece.interval)))
    is CarPiece.ServiceNotKnown -> copy(maintenance = maintenance.notKnown(piece.item, piece.at))
    is CarPiece.QuickCheck -> copy(maintenance = maintenance.offered(piece.at))
    is CarPiece.Logged -> this
    is CarPiece.Scanned -> copy(scans = scans.withNewest(piece.scan) { it.at.savedAs(piece.scan.at) })
    is CarPiece.Cleared -> copy(clears = clears.withNewest(piece.clear) { it.at.savedAs(piece.clear.at) })
    is CarPiece.Diagnosed -> withDiagnosis(piece.diagnosis)
}

private fun SavedCar.answeredSince(): Set<CriticalDetail> {
    val saidAt = notKnown[CriticalDetail.Odometer] ?: return told.known()
    val readSince = odometers.newest?.let { it.at.toEpochMilliseconds() >= saidAt.toEpochMilliseconds() } ?: false
    return if (readSince) told.known() + CriticalDetail.Odometer else told.known()
}

private fun SavedCar.withDiagnosis(arrived: Diagnosis): SavedCar {
    val here = diagnoses.lastOrNull { it.call.savedAs(arrived.call) }
    return copy(diagnoses = diagnoses.withNewest(arrived.withCopy { arrived.copyBeside(here) }) { it === here })
}

private fun Diagnosis.copyBeside(here: Diagnosis?): OutcomeCopy {
    val judgedHere = here?.state as? DiagnosisState.Judged ?: return OutcomeCopy.Withheld
    return if (judgedHere.result == (state as? DiagnosisState.Judged)?.result) judgedHere.copy else OutcomeCopy.Withheld
}

private fun <T> List<T>.withNewest(new: T, isSame: (T) -> Boolean): List<T> {
    val at = indexOfLast(isSame)
    return if (at < 0) this + new else toMutableList().apply { set(at, new) }
}

private fun Instant.savedAs(other: Instant): Boolean = toEpochMilliseconds() == other.toEpochMilliseconds()
