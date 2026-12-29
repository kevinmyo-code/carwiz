package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.LivePid
import app.otto.obd.Reading
import kotlin.time.Instant

data class UnfiledDrive(val started: Instant, val ended: Instant, val readings: Map<LivePid, List<DriveSample>>, val codesSet: List<CodeSet>) {
    fun of(car: CarId) = RecordedDrive(car, started, ended, readings, codesSet)
}

internal data class WaitingReads(
    val guesses: Set<VinGuess> = emptySet(),
    val scans: List<Scan> = emptyList(),
    val drives: Map<Instant, UnfiledDrive> = emptyMap(),
) {
    fun with(guessed: List<VinGuess>, garage: Garage) = copy(guesses = guesses + guessed, scans = scans + garage.scansOf(guessed))

    fun with(drive: UnfiledDrive) = copy(drives = drives + (drive.started to drive))
}

private fun Garage.scansOf(guesses: List<VinGuess>): List<Scan> =
    guesses.mapNotNull { guess -> car(guess.car)?.scans?.firstOrNull { it.at == guess.scannedAt } }

internal fun Garage.filing(vin: Vin, waiting: WaitingReads): Garage {
    val owner = carWith(vin)?.id
    return copy(cars = cars.map { if (it.id == owner) it.taking(waiting.scans, vin) else it.without(waiting.guesses) })
}

private fun SavedCar.without(guesses: Set<VinGuess>): SavedCar = copy(scans = scans.filterNot { VinGuess(id, it.at) in guesses })

private fun SavedCar.taking(waiting: List<Scan>, vin: Vin): SavedCar {
    val here = scans.filter { scan -> waiting.none { it.at == scan.at } }
    return copy(scans = (here + waiting.map { it.copy(reads = it.reads.copy(vin = Reading.Read(vin))) }).sortedBy(Scan::at))
}
