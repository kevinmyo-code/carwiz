package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Vin

interface OwnCars {
    suspend fun all(): List<OwnCar>

    suspend fun pick(car: CarId): CarChange

    suspend fun add(name: String?): CarId

    suspend fun rename(car: CarId, name: String): CarChange

    suspend fun delete(car: CarId): CarDeleted

    suspend fun checkVin(car: CarId, said: String): OwnVinCheck

    suspend fun saveVin(car: CarId, vin: Vin): OwnVinCheck

    suspend fun saveFoundAsNew(name: String?): FoundCar

    suspend fun saveFoundOn(car: CarId): FoundCar

    suspend fun foundIsNotMine(): GuestScan?
}

data class OwnCar(val id: CarId, val name: String, val details: CarDetails)

enum class CarChange { Done, NoCar }

sealed interface CarDeleted {
    data class Done(val leftBehind: Set<CarLeftBehind>) : CarDeleted

    data object NoCar : CarDeleted
}

enum class CarLeftBehind { Notes, Drives, Photo, Model3d, Walk, Reports }

sealed interface OwnVinCheck {
    data class Fits(val vin: Vin) : OwnVinCheck

    enum class Refused : OwnVinCheck { NotAVin, OnAnotherCar, ReadFromCar, AlreadySet, NoCar }
}

sealed interface FoundCar {
    data class Saved(val car: CarId) : FoundCar

    data object NothingWaiting : FoundCar

    data object DoesNotFit : FoundCar
}
