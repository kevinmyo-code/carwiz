package app.otto.ios

import app.otto.garage.CarLeftover

enum class CarFileLeft {
    Photo,
    Model3d,
    Walk,
}

internal val CarLeftover.fileLeft: CarFileLeft?
    get() = when (this) {
        CarLeftover.Photo -> CarFileLeft.Photo
        CarLeftover.Model3d -> CarFileLeft.Model3d
        CarLeftover.Walk -> CarFileLeft.Walk
        else -> null
    }
