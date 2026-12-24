package app.otto.background

import android.content.Context
import app.otto.garage.DriveAlert
import app.otto.graph.AlertedCar
import app.otto.graph.DriveAlertPost
import app.otto.model.Units
import app.otto.obd.DebugLog

class DriveAlertNotifications(private val context: Context, private val units: Units, private val log: DebugLog) : DriveAlertPost {
    override fun post(alert: DriveAlert, car: AlertedCar?, silent: Boolean) = context.postDriveAlert(alert, car, units, log, silent)

    override fun heatIsOver() = context.takeDownHotEngineAlert()
}
