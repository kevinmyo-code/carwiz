package app.otto.garage

import app.otto.model.OdometerReadings
import kotlin.time.Instant

internal fun SavedCar.placing(pieces: List<CarPiece>): SavedCar {
    val placed = pieces.fold(this, SavedCar::placing)
    return placed.copy(
        odometers = odometers.placing(pieces),
        maintenance = placed.maintenance.holding(pieces.filterIsInstance<CarPiece.Logged>().associate { it.entry to it.copies }),
        scans = if (pieces.any { it is CarPiece.Scanned }) placed.scans.sortedBy(Scan::at) else scans,
    )
}

private fun SavedCar.placing(piece: CarPiece): SavedCar = when (piece) {
    is CarPiece.Identity -> copy(vin = piece.vin, decode = decode.takeIf { vin == piece.vin })
    is CarPiece.Named -> named(piece.name, piece.byOtto)
    is CarPiece.Told -> copy(told = piece.field.copied(piece.details, told))
    is CarPiece.NotKnown -> copy(notKnown = notKnown + (piece.detail to piece.at))
    is CarPiece.Interval -> copy(maintenance = maintenance.copy(intervals = maintenance.intervals + (piece.item to piece.interval)))
    is CarPiece.ServiceNotKnown -> copy(maintenance = maintenance.copy(notKnown = maintenance.notKnown + (piece.item to piece.at)))
    is CarPiece.QuickCheck -> copy(maintenance = maintenance.offered(piece.at))
    is CarPiece.OdometerTold, is CarPiece.OdometerRead, is CarPiece.Logged -> this
    is CarPiece.Scanned -> copy(scans = scans.withNewest(piece.scan) { it.at.savedAs(piece.scan.at) })
    is CarPiece.Cleared -> copy(clears = clears.withNewest(piece.clear) { it.at.savedAs(piece.clear.at) })
    is CarPiece.Diagnosed -> withDiagnosis(piece.diagnosis)
}

private fun OdometerReadings.placing(pieces: List<CarPiece>): OdometerReadings {
    val toldNow = pieces.filterIsInstance<CarPiece.OdometerTold>().lastOrNull()
    val readNow = pieces.filterIsInstance<CarPiece.OdometerRead>().lastOrNull()
    return OdometerReadings.saved(toldNow?.reading ?: told, readNow?.reading ?: car, readNow?.conflictConfirmed ?: conflictConfirmed)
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
