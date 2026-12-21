package app.otto.garage

import kotlin.time.Instant

internal fun SavedCar.placing(pieces: List<CarPiece>): SavedCar {
    val placed = pieces.fold(this, SavedCar::placing)
    return placed.copy(
        maintenance = placed.maintenance.withMissing(pieces.filterIsInstance<CarPiece.Logged>()),
        scans = if (pieces.any { it is CarPiece.Scanned }) placed.scans.sortedBy(Scan::at).takeLast(SavedCar.SCANS_KEPT) else scans,
        diagnoses = if (pieces.any { it is CarPiece.Diagnosed }) placed.diagnoses.sortedBy(Diagnosis::call).takeLast(Diagnosis.MOST_PER_CAR) else diagnoses,
    )
}

private fun SavedCar.placing(piece: CarPiece): SavedCar = when (piece) {
    is CarPiece.Identity -> copy(name = piece.name, vin = piece.vin, decode = decode.takeIf { vin == piece.vin })
    is CarPiece.Details -> copy(told = piece.told, notKnown = piece.notKnown)
    is CarPiece.Odometer -> copy(odometers = piece.readings)
    is CarPiece.Upkeep -> copy(maintenance = maintenance.copy(notKnown = piece.notKnown, offeredAt = piece.offeredAt, intervals = piece.intervals))
    is CarPiece.Logged -> this
    is CarPiece.Scanned -> copy(scans = scans.withNewest(piece.scan) { it.at.savedAs(piece.scan.at) })
    is CarPiece.Cleared -> copy(clears = clears.withNewest(piece.clear) { it.at.savedAs(piece.clear.at) })
    is CarPiece.Diagnosed -> withDiagnosis(piece.diagnosis)
}

private fun SavedCar.withDiagnosis(arrived: Diagnosis): SavedCar {
    val here = diagnoses.lastOrNull { it.call.savedAs(arrived.call) }
    return copy(diagnoses = diagnoses.withNewest(arrived.withCopy { arrived.copyBeside(here) }) { it === here })
}

private fun Diagnosis.copyBeside(here: Diagnosis?): OutcomeCopy {
    val judgedHere = here?.state as? DiagnosisState.Judged ?: return OutcomeCopy.Withheld
    return if (judgedHere.result == (state as? DiagnosisState.Judged)?.result) judgedHere.copy else OutcomeCopy.Withheld
}

private fun MaintenanceLog.withMissing(arrived: List<CarPiece.Logged>): MaintenanceLog {
    val copiesHere = entries.groupingBy(::entryText).eachCount()
    return copy(entries = entries + arrived.filter { it.copy > (copiesHere[entryText(it.entry)] ?: 0) }.map { it.entry })
}

private fun <T> List<T>.withNewest(new: T, isSame: (T) -> Boolean): List<T> {
    val at = indexOfLast(isSame)
    return if (at < 0) this + new else toMutableList().apply { set(at, new) }
}

private fun Instant.savedAs(other: Instant): Boolean = toEpochMilliseconds() == other.toEpochMilliseconds()
