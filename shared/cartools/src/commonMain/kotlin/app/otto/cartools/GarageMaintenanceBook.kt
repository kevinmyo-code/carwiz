package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.SavedGarage
import app.otto.garage.logService
import app.otto.garage.quickCheckOffered
import app.otto.garage.serviceNotKnown
import app.otto.model.CarId
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.voice.Logged
import app.otto.voice.MaintenanceBook
import kotlin.time.Instant

class GarageMaintenanceBook(private val garage: SavedGarage, private val now: () -> Instant) : MaintenanceBook {
    override suspend fun log(entry: ServiceEntry): Logged = onSelectedCar { current, id -> current.logService(id, entry) }

    override suspend fun notKnown(item: ServiceItem): Logged = onSelectedCar { current, id -> current.serviceNotKnown(id, item, now()) }

    override suspend fun quickCheckOffered(): Logged = onSelectedCar { current, id -> current.quickCheckOffered(id, now()) }

    private suspend fun onSelectedCar(change: (Garage, CarId) -> Garage): Logged = garage.edit { current ->
        val id = current.ownCar?.takeIf { current.car(it) != null } ?: return@edit current to Logged.NoCar
        change(current, id) to Logged.Saved
    }
}
