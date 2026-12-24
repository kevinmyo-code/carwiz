package app.otto.ios

import app.otto.garage.DriveAlert
import app.otto.graph.AlertedCar
import app.otto.graph.DriveAlertPost
import app.otto.model.Units
import app.otto.obd.DebugLog

internal class PhoneDriveAlerts(private val poster: DriveAlertPoster, private val units: () -> Units, private val log: DebugLog) : DriveAlertPost {
    override fun post(alert: DriveAlert, car: AlertedCar?, silent: Boolean) =
        poster.post(DriveAlertNotice(alert, driveAlertView(alert, car?.make, units()), car?.name, silent, log))

    override fun heatIsOver() = poster.takeDown(HEAT)
}
