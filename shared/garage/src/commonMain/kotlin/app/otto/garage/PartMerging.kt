package app.otto.garage

import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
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

private fun CarPiece.over(older: CarPiece): CarPiece = when (this) {
    is CarPiece.Identity -> CarPiece.Identity(vin ?: (older as CarPiece.Identity).vin)
    is CarPiece.Named -> if (byOtto && !(older as CarPiece.Named).byOtto) older else this
    is CarPiece.Told -> copy(details = details.orElse((older as CarPiece.Told).details))
    is CarPiece.Noted -> if ((older as CarPiece.Noted).at > at) older else this
    is CarPiece.Odometer -> CarPiece.Odometer(readings.over((older as CarPiece.Odometer).readings))
    is CarPiece.Logged -> if ((older as CarPiece.Logged).copies > copies) older else this
    is CarPiece.Diagnosed -> if ((older as CarPiece.Diagnosed).diagnosis.state.steps > diagnosis.state.steps) older else this
    is CarPiece.Interval, is CarPiece.Scanned, is CarPiece.Cleared -> this
}

private fun OdometerReadings.over(older: OdometerReadings): OdometerReadings {
    val told = latest(older.told, told)
    val car = latest(older.car, car)
    val confirmed = listOf(this, older).any { it.conflictConfirmed && it.told == told && it.car == car }
    return OdometerReadings.saved(told, car, confirmed)
}

private fun latest(older: OdometerReading?, newer: OdometerReading?): OdometerReading? = listOfNotNull(newer, older).maxByOrNull { it.at }

private val DiagnosisState.steps: Int
    get() = when (this) {
        DiagnosisState.Open -> 0
        is DiagnosisState.Fixed -> 1
        is DiagnosisState.Judged -> 2
    }
