package app.otto.ui

import app.otto.garage.Garage
import app.otto.model.CarId
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import kotlin.time.Instant

fun Route.shownIn(garage: Garage, pastCalls: PastCalls): Route = when {
    this is Route.Transcript && pastCalls.call(started) == null -> Route.PastCalls
    needsCar()?.let { garage.car(it) == null } == true -> Route.Home
    else -> this
}

fun PastCalls.call(started: Instant): PastCall? = (this as? PastCalls.Kept)?.calls?.firstOrNull { it.started == started }

private fun Route.needsCar(): CarId? = when (this) {
    is Route.Car -> id
    is Route.Codes -> car
    is Route.DriveHistory -> car
    is Route.HealthHistory -> car
    is Route.FreezeFrame -> car
    is Route.CarPage -> car
    is Route.LiveData, is Route.AddCar, is Route.Transcript, is Route.TakeCar, Route.Home, Route.Garage, Route.Adapter, Route.Settings, Route.Memory, Route.PastCalls, Route.Notices -> null
}

val Route.scansFor: CarId?
    get() = when (this) {
        is Route.Car -> id
        is Route.DriveHistory -> car
        is Route.HealthHistory -> car
        else -> null
    }

val Route.page: String
    get() = if (this is Route.LogbookEntry) "entry of ${car.value}" else Route.saved(this)

fun Route.leadsBackTo(other: Route): Boolean = generateSequence(back) { it.back }.any { it == other }
