package app.otto.graph

import app.otto.garage.DriveAlert

fun interface DriveAlertPost {
    fun post(alert: DriveAlert, make: String?, silent: Boolean)
}
