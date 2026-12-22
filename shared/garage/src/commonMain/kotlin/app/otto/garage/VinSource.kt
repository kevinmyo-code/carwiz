package app.otto.garage

enum class VinSource { Car, User }

val SavedCar.vinSource: VinSource?
    get() = vin?.let { known -> if (scans.any { it.vin == known }) VinSource.Car else VinSource.User }
