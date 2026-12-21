package app.otto.garage

import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.known
import app.otto.sync.PartKey
import kotlin.time.Instant
import kotlinx.serialization.json.JsonElement

internal fun mergedPart(key: PartKey, older: JsonElement, newer: JsonElement): JsonElement? {
    val old = readPart(key, older) ?: return null
    val new = readPart(key, newer) ?: return null
    if (old !is GaragePart.OfCar || new !is GaragePart.OfCar) return newer
    return when (val late = new.piece) {
        is CarPiece.Identity -> late.over(old.piece as CarPiece.Identity).body()
        is CarPiece.Details -> late.over(old.piece as CarPiece.Details).body()
        is CarPiece.Odometer -> CarPiece.Odometer(late.readings.over((old.piece as CarPiece.Odometer).readings)).body()
        is CarPiece.Upkeep -> late.over(old.piece as CarPiece.Upkeep).body()
        is CarPiece.Diagnosed -> if ((old.piece as CarPiece.Diagnosed).diagnosis.state.steps > late.diagnosis.state.steps) older else newer
        is CarPiece.Logged, is CarPiece.Scanned, is CarPiece.Cleared -> newer
    }
}

private fun CarPiece.Identity.over(older: CarPiece.Identity) =
    CarPiece.Identity(name.takeIf { it != UNNAMED_CAR } ?: older.name, vin ?: older.vin)

private fun CarPiece.Details.over(older: CarPiece.Details): CarPiece.Details {
    val told = told.orElse(older.told)
    return CarPiece.Details(told, latest(older.notKnown, notKnown) - told.known())
}

private fun CarPiece.Upkeep.over(older: CarPiece.Upkeep) =
    CarPiece.Upkeep(latest(older.notKnown, notKnown), listOfNotNull(offeredAt, older.offeredAt).maxOrNull(), older.intervals + intervals)

private fun OdometerReadings.over(older: OdometerReadings): OdometerReadings {
    val told = latest(older.told, told)
    val car = latest(older.car, car)
    val confirmed = listOf(this, older).any { it.conflictConfirmed && it.told == told && it.car == car }
    return OdometerReadings.saved(told, car, confirmed)
}

private fun latest(older: OdometerReading?, newer: OdometerReading?): OdometerReading? = listOfNotNull(newer, older).maxByOrNull { it.at }

private fun <T> latest(older: Map<T, Instant>, newer: Map<T, Instant>): Map<T, Instant> =
    (older.keys + newer.keys).associateWith { listOfNotNull(older[it], newer[it]).max() }

private val DiagnosisState.steps: Int
    get() = when (this) {
        DiagnosisState.Open -> 0
        is DiagnosisState.Fixed -> 1
        is DiagnosisState.Judged -> 2
    }
