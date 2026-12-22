package app.otto.voice.demo

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.CarChange
import app.otto.voice.CarDeleted
import app.otto.voice.FoundCar
import app.otto.voice.GuestScan
import app.otto.voice.OwnCar
import app.otto.voice.OwnCars
import app.otto.voice.OwnVinCheck

object NoOwnCars : OwnCars {
    override suspend fun all(): List<OwnCar> = emptyList()

    override suspend fun pick(car: CarId): CarChange = CarChange.NoCar

    override suspend fun add(name: String?): CarId = error("this call has no garage to add a car to")

    override suspend fun rename(car: CarId, name: String): CarChange = CarChange.NoCar

    override suspend fun delete(car: CarId): CarDeleted = CarDeleted.NoCar

    override suspend fun checkVin(car: CarId, said: String): OwnVinCheck = OwnVinCheck.Refused.NoCar

    override suspend fun saveVin(car: CarId, vin: Vin): OwnVinCheck = OwnVinCheck.Refused.NoCar

    override suspend fun saveFoundAsNew(name: String?): FoundCar = FoundCar.NothingWaiting

    override suspend fun saveFoundOn(car: CarId): FoundCar = FoundCar.NothingWaiting

    override suspend fun foundIsNotMine(): GuestScan? = null
}
