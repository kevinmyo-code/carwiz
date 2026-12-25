package app.otto.graph

import app.otto.garage.DriveAlert

data class AlertedCar(val name: String, val make: String?)

fun interface DriveAlertPost {
    fun post(alert: DriveAlert, car: AlertedCar?, silent: Boolean)

    fun heatIsOver() = Unit
}
