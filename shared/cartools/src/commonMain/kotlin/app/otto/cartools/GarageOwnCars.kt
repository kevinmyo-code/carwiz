package app.otto.cartools

import app.otto.garage.CarDeletion
import app.otto.garage.CarLeftover
import app.otto.garage.Garage
import app.otto.garage.ReadEnd
import app.otto.garage.SavedGarage
import app.otto.garage.Scanning
import app.otto.garage.TypedVin
import app.otto.garage.VinSource
import app.otto.garage.givenNameOrUnnamed
import app.otto.garage.readTypedVin
import app.otto.garage.typeVin
import app.otto.garage.vinSource
import app.otto.model.CarId
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.voice.CarChange
import app.otto.voice.CarDeleted
import app.otto.voice.CarLeftBehind
import app.otto.voice.FoundCar
import app.otto.voice.GuestScan
import app.otto.voice.OwnCar
import app.otto.voice.OwnCars
import app.otto.voice.OwnVinCheck

class GarageOwnCars(
    private val garage: SavedGarage,
    private val deletion: CarDeletion,
    private val scanning: Scanning,
    private val newCarId: () -> CarId,
    private val units: () -> Units,
) : OwnCars {
    override suspend fun all(): List<OwnCar> = garage.load().cars.map { OwnCar(it.id, it.name, it.details) }

    override suspend fun pick(car: CarId): CarChange = change(car) { it.select(car) }

    override suspend fun add(name: String?): CarId = newCarId().also { id -> garage.update { it.add(id, givenNameOrUnnamed(name)) } }

    override suspend fun rename(car: CarId, name: String): CarChange = change(car) { it.rename(car, name) }

    override suspend fun delete(car: CarId): CarDeleted =
        if (garage.load().car(car) == null) CarDeleted.NoCar else CarDeleted.Done(deletion.delete(car).mapTo(mutableSetOf(), ::leftBehind))

    override suspend fun checkVin(car: CarId, said: String): OwnVinCheck = garage.load().check(car, said)

    override suspend fun saveVin(car: CarId, vin: Vin): OwnVinCheck = garage.edit { before ->
        val check = before.check(car, vin.value)
        (if (check is OwnVinCheck.Fits) before.typeVin(car, vin.value) else before) to check
    }

    override suspend fun saveFoundAsNew(name: String?): FoundCar = scanning.addCar(name)?.let(FoundCar::Saved) ?: FoundCar.NothingWaiting

    override suspend fun saveFoundOn(car: CarId): FoundCar = when (val end = scanning.claim(car)) {
        is ReadEnd.Filed -> FoundCar.Saved(end.car)
        is ReadEnd.Unfiled -> FoundCar.DoesNotFit
        is ReadEnd.Failed, is ReadEnd.Looked, null -> FoundCar.NothingWaiting
    }

    override suspend fun foundIsNotMine(): GuestScan? = scanning.notMine()?.let { guestScan(it.scan, it.decode, units()) }

    private suspend fun change(car: CarId, edit: (Garage) -> Garage): CarChange = garage.edit { before ->
        if (before.car(car) == null) before to CarChange.NoCar else edit(before) to CarChange.Done
    }

    private fun Garage.check(id: CarId, said: String): OwnVinCheck {
        val car = car(id) ?: return OwnVinCheck.Refused.NoCar
        return when (val typed = readTypedVin(id, said)) {
            TypedVin.Empty, TypedVin.NotAVin -> OwnVinCheck.Refused.NotAVin
            TypedVin.InGarage -> OwnVinCheck.Refused.OnAnotherCar
            is TypedVin.Ready -> when {
                car.vin == typed.vin -> OwnVinCheck.Refused.AlreadySet
                car.vinSource == VinSource.Car -> OwnVinCheck.Refused.ReadFromCar
                else -> OwnVinCheck.Fits(typed.vin)
            }
        }
    }

    private fun leftBehind(part: CarLeftover): CarLeftBehind = when (part) {
        CarLeftover.Notes -> CarLeftBehind.Notes
        CarLeftover.Drives -> CarLeftBehind.Drives
        CarLeftover.Photo -> CarLeftBehind.Photo
        CarLeftover.Model3d -> CarLeftBehind.Model3d
        CarLeftover.Walk -> CarLeftBehind.Walk
        CarLeftover.Reports -> CarLeftBehind.Reports
    }
}
