package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading
import kotlin.time.Instant

internal data class VinGuess(val car: CarId, val scannedAt: Instant)

internal fun Garage.correcting(guesses: List<VinGuess>, vin: Vin?): Garage {
    val owner = vin?.let(::carWith)?.id ?: return this
    val wrong = guesses.filter { it.car != owner }.toSet()
    fun isWrong(car: SavedCar, scan: Scan) = VinGuess(car.id, scan.at) in wrong
    val moved = cars.flatMap { car -> car.scans.filter { isWrong(car, it) } }.map { it.copy(reads = it.reads.copy(vin = Reading.Read(vin))) }
    if (moved.isEmpty()) return this
    return copy(
        cars = cars.map { car ->
            if (car.id == owner) car.copy(scans = (moved + car.scans).sortedBy(Scan::at)) else car.copy(scans = car.scans.filterNot { isWrong(car, it) })
        },
    )
}
