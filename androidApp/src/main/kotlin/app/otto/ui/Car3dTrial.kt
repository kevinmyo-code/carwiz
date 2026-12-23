package app.otto.ui

import app.otto.garage.model3d.Car3dShelf
import app.otto.garage.walk.CarWalking
import app.otto.walk.WalkGear

class Car3dTrial(val models: Car3dShelf, val walk: CarWalking, openGear: () -> WalkGear) {
    val gear: WalkGear by lazy(openGear)
}
