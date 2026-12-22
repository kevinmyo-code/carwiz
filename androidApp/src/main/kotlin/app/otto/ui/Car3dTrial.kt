package app.otto.ui

import app.otto.walk.WalkGear

class Car3dTrial(val models: Car3dViewModel, val walk: CarWalkViewModel, openGear: () -> WalkGear) {
    val gear: WalkGear by lazy(openGear)
}
