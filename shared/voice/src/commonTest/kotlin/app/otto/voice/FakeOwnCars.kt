package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin

class FakeOwnCars(vararg cars: OwnCar) : OwnCars {
    val cars = cars.toMutableList()
    val vins = mutableMapOf<CarId, Vin>()
    val readFromCar = mutableSetOf<CarId>()
    var leftBehind: Set<CarLeftBehind> = emptySet()
    var found: GuestScan? = null
    var onlyFits: CarId? = null
    var afterPick: suspend () -> Unit = {}
    var picked: CarId? = cars.firstOrNull()?.id
        private set
    val snapshot: CarSnapshot
        get() = cars.firstOrNull { it.id == picked }?.let { gtiNotSetUp.copy(car = it.name, setup = gtiNotSetUp.setup.copy(details = it.details), id = it.id) } ?: CarSnapshot.NoCar

    override suspend fun all(): List<OwnCar> = cars.toList()

    override suspend fun pick(car: CarId): CarChange = changing(car) { picked = car }.also { afterPick() }

    override suspend fun add(name: String?): CarId = CarId("added ${cars.size}").also {
        cars += OwnCar(it, name ?: "New car", CarDetails.None)
        picked = it
    }

    override suspend fun rename(car: CarId, name: String): CarChange = changing(car) { at -> cars[at] = cars[at].copy(name = name) }

    override suspend fun delete(car: CarId): CarDeleted = when (changing(car) { cars.removeAt(it) }) {
        CarChange.NoCar -> CarDeleted.NoCar
        CarChange.Done -> {
            if (picked == car) picked = cars.firstOrNull()?.id
            CarDeleted.Done(leftBehind)
        }
    }

    override suspend fun checkVin(car: CarId, said: String): OwnVinCheck {
        val vin = Vin.parse(said.uppercase()) ?: return OwnVinCheck.Refused.NotAVin
        return when {
            cars.none { it.id == car } -> OwnVinCheck.Refused.NoCar
            vins[car] == vin -> OwnVinCheck.Refused.AlreadySet
            car in readFromCar -> OwnVinCheck.Refused.ReadFromCar
            vin in vins.values -> OwnVinCheck.Refused.OnAnotherCar
            else -> OwnVinCheck.Fits(vin)
        }
    }

    override suspend fun saveVin(car: CarId, vin: Vin): OwnVinCheck = checkVin(car, vin.value).also { if (it is OwnVinCheck.Fits) vins[car] = vin }

    override suspend fun saveFoundAsNew(name: String?): FoundCar {
        if (found == null) return FoundCar.NothingWaiting
        found = null
        return FoundCar.Saved(add(name))
    }

    override suspend fun saveFoundOn(car: CarId): FoundCar = when {
        found == null -> FoundCar.NothingWaiting
        onlyFits.let { it != null && it != car } -> FoundCar.DoesNotFit
        else -> {
            found = null
            picked = car
            FoundCar.Saved(car)
        }
    }

    override suspend fun foundIsNotMine(): GuestScan? = found.also { found = null }

    private fun changing(car: CarId, change: (Int) -> Unit): CarChange {
        val at = cars.indexOfFirst { it.id == car }
        if (at < 0) return CarChange.NoCar
        change(at)
        return CarChange.Done
    }
}
