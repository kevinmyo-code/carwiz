package app.otto.cartools

import app.otto.garage.Fix
import app.otto.garage.FixSource
import app.otto.garage.Garage
import app.otto.garage.SavedGarage
import app.otto.garage.deleteService
import app.otto.garage.editService
import app.otto.garage.fixed
import app.otto.garage.logService
import app.otto.garage.openCodedDiagnoses
import app.otto.garage.quickCheckOffered
import app.otto.garage.serviceNotKnown
import app.otto.garage.setIntervals
import app.otto.model.CarId
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceInterval
import app.otto.model.ServiceItem
import app.otto.obd.DtcCode
import app.otto.voice.FixLink
import app.otto.voice.LogChange
import app.otto.voice.Logged
import app.otto.voice.MaintenanceBook
import app.otto.voice.NumberedEntry
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class GarageMaintenanceBook(
    private val garage: SavedGarage,
    private val now: () -> Instant,
    private val zone: () -> TimeZone,
) : MaintenanceBook {
    override suspend fun log(entry: ServiceEntry): Logged = onSelectedCar { current, id -> current.logService(id, entry, now(), zone()) }

    override suspend fun edit(target: NumberedEntry, changed: ServiceEntry): LogChange =
        onEntry(target) { current, id -> current.editService(id, target.at, target.entry, changed, now(), zone()) }

    override suspend fun delete(target: NumberedEntry): LogChange = onEntry(target) { current, id -> current.deleteService(id, target.at, target.entry) }

    override suspend fun notKnown(item: ServiceItem): Logged = onSelectedCar { current, id -> current.serviceNotKnown(id, item, now()) }

    override suspend fun setInterval(item: ServiceItem, interval: ServiceInterval): Logged =
        onSelectedCar { current, id -> current.setIntervals(id, mapOf(item to interval)) }

    override suspend fun quickCheckOffered(): Logged = onSelectedCar { current, id -> current.quickCheckOffered(id, now()) }

    override suspend fun linkFix(target: NumberedEntry, code: String, kind: RepairKind): FixLink = garage.edit { current ->
        val car = current.ownCar?.let(current::car) ?: return@edit current to FixLink.NoCar
        if (car.maintenance.entries.getOrNull(target.at) != target.entry) return@edit current to FixLink.Moved
        val open = DtcCode.parse(code)?.takeIf { parsed -> car.openCodedDiagnoses.any { parsed in it.codes } } ?: return@edit current to FixLink.NotOpen
        current.fixed(car.id, open, Fix(FixSource.Logged(target.entry), kind)) to FixLink.Saved
    }

    private suspend fun onSelectedCar(change: (Garage, CarId) -> Garage): Logged = garage.edit { current ->
        val id = current.ownCar?.takeIf { current.car(it) != null } ?: return@edit current to Logged.NoCar
        change(current, id) to Logged.Saved
    }

    private suspend fun onEntry(target: NumberedEntry, change: (Garage, CarId) -> Garage): LogChange = garage.edit { current ->
        val car = current.ownCar?.let(current::car) ?: return@edit current to LogChange.NoCar
        if (car.maintenance.entries.getOrNull(target.at) != target.entry) return@edit current to LogChange.Moved
        change(current, car.id) to LogChange.Saved
    }
}
