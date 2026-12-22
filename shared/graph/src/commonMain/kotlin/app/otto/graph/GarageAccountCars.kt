package app.otto.graph

import app.otto.garage.AccountCarId
import app.otto.garage.Garage
import app.otto.garage.SavedGarage
import app.otto.garage.accountIdOf
import app.otto.garage.carSyncedAs
import app.otto.model.CarId
import app.otto.voice.AccountCars
import app.otto.voice.CarNames

internal class GarageAccountCars(private val garage: SavedGarage) : AccountCars {
    override suspend fun read(): CarNames = NamesIn(garage.load())

    private class NamesIn(private val garage: Garage) : CarNames {
        override fun onAccount(car: CarId): String = garage.accountIdOf(car)?.value ?: car.value

        override fun onPhone(name: String): CarId = garage.carSyncedAs(AccountCarId(name)) ?: CarId(name)
    }
}
