package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin

sealed interface FilingTarget {
    val car: CarId

    data class UserPicked(override val car: CarId) : FilingTarget

    data class LastRead(override val car: CarId) : FilingTarget

    data class FirstScan(override val car: CarId) : FilingTarget
}

internal sealed interface Filing {
    val car: SavedCar

    data class VinMatch(override val car: SavedCar) : Filing

    data class UserPicked(override val car: SavedCar) : Filing

    data class LastRead(override val car: SavedCar) : Filing

    data class FirstScan(override val car: SavedCar) : Filing
}

internal fun Filing.filed(scan: Scan, vin: Vin?): SavedCar = when (this) {
    is Filing.VinMatch, is Filing.LastRead -> car.scanned(scan)
    is Filing.UserPicked, is Filing.FirstScan -> car.copy(vin = car.vin ?: vin).scanned(scan)
}
