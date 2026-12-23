package app.otto.garage.model3d

import app.otto.garage.SavedCar
import app.otto.garage.needsWork
import app.otto.garage.partHistory
import kotlin.time.Instant

fun SavedCar.dueSpots(model: Car3dModel, now: Instant): Set<CarSpot> =
    model.spots.filter { spot -> partHistory(spot.part, now).due.any { it.needsWork } }.toSet()
