package app.otto.garage

import app.otto.sync.PartKey
import kotlinx.serialization.json.JsonElement

internal fun mergedPart(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement? {
    val old = readPart(key, older) ?: return null
    val new = readPart(key, newer) ?: return null
    if (old !is GaragePart.OfCar || new !is GaragePart.OfCar) return newer
    return when (val merged = new.piece.over(old.piece)) {
        new.piece -> newer
        old.piece -> older
        else -> merged.body()
    }
}

internal fun CarPiece.over(older: CarPiece): CarPiece = when (this) {
    is CarPiece.Identity -> CarPiece.Identity(vin ?: (older as CarPiece.Identity).vin)
    is CarPiece.Named -> if (byOtto && !(older as CarPiece.Named).byOtto) older else this
    is CarPiece.Told -> copy(details = details.orElse((older as CarPiece.Told).details))
    is CarPiece.Noted -> if ((older as CarPiece.Noted).at > at) older else this
    is CarPiece.OdometerTold -> if ((older as CarPiece.OdometerTold).reading.at > reading.at) older else this
    is CarPiece.OdometerRead -> readOver(older as CarPiece.OdometerRead)
    is CarPiece.Logged -> if ((older as CarPiece.Logged).copies > copies) older else this
    is CarPiece.Diagnosed -> CarPiece.Diagnosed(diagnosis.over((older as CarPiece.Diagnosed).diagnosis))
    is CarPiece.LeftFactoryWith -> if ((older as CarPiece.LeftFactoryWith).sheet.givenAt > sheet.givenAt) older else this
    is CarPiece.Interval, is CarPiece.Scanned, is CarPiece.Cleared -> this
}

private fun CarPiece.OdometerRead.readOver(older: CarPiece.OdometerRead): CarPiece.OdometerRead = when {
    older.reading.at > reading.at -> older
    older.reading == reading -> copy(conflictConfirmed = conflictConfirmed || older.conflictConfirmed)
    else -> this
}

private fun Diagnosis.over(older: Diagnosis): Diagnosis =
    if (older.state.standsOver(state)) older.learningFrom(this) else learningFrom(older)

private fun DiagnosisState.standsOver(newer: DiagnosisState): Boolean = when {
    this is DiagnosisState.Judged && newer is DiagnosisState.Judged -> at < newer.at
    this is DiagnosisState.Fixed && newer is DiagnosisState.Fixed -> compareValues(answer?.at, newer.answer?.at) > 0
    else -> steps > newer.steps
}

private fun Diagnosis.learningFrom(other: Diagnosis): Diagnosis = copy(state = state.learningFrom(other.state))

private fun DiagnosisState.learningFrom(other: DiagnosisState): DiagnosisState = when {
    this is DiagnosisState.Fixed && other is DiagnosisState.Fixed -> copy(asks = (asks + other.asks).distinct().sorted())
    this is DiagnosisState.Confirmed && other is DiagnosisState.Confirmed -> copy(monitorsFinished = monitorsFinished || proof == other.proof && other.monitorsFinished)
    else -> this
}

private val DiagnosisState.steps: Int
    get() = when (this) {
        DiagnosisState.Open -> 0
        is DiagnosisState.Fixed -> 1
        is DiagnosisState.Judged -> 2
    }
