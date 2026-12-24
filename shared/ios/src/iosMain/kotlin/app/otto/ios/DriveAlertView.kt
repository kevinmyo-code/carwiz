package app.otto.ios

import app.otto.garage.DriveAlert
import app.otto.garage.alertTemperature
import app.otto.garage.alertTrim
import app.otto.model.Units
import app.otto.obd.CodeKind

sealed class DriveAlertView(val slot: String)

class NewCodeAlertView internal constructor(val code: String, val pending: Boolean, val meaning: CodeMeaningView) : DriveAlertView(CODES)

class NewCodesAlertView internal constructor(val codes: List<String>) : DriveAlertView(CODES)

class HotEngineAlertView internal constructor(val coolant: String) : DriveAlertView(HEAT)

class TrimMovedAlertView internal constructor(val bank: Int, val from: String, val to: String) : DriveAlertView(TRIM)

class TrimTotalAlertView internal constructor(val bank: Int, val total: String, val lean: Boolean) : DriveAlertView(TRIM)

object CarSilentAlertView : DriveAlertView("car-alert-silence")

internal fun driveAlertView(alert: DriveAlert, make: String?, units: Units): DriveAlertView = when (alert) {
    is DriveAlert.NewCodes -> alert.codes.singleOrNull()?.let { NewCodeAlertView(it.code.value, it.kind == CodeKind.Pending, codeMeaningView(it.code, make)) }
        ?: NewCodesAlertView(alert.codes.map { it.code.value })
    is DriveAlert.Overheating -> HotEngineAlertView(alertTemperature(alert.celsius, units))
    is DriveAlert.LongTrimMoved -> TrimMovedAlertView(alert.bank.number, alertTrim(alert.from), alertTrim(alert.to))
    is DriveAlert.TrimTotalBeyond -> TrimTotalAlertView(alert.bank.number, alertTrim(alert.total), lean = alert.total > 0)
    DriveAlert.CarWentSilent -> CarSilentAlertView
}

internal const val HEAT = "car-alert-heat"
private const val CODES = "car-alert-codes"
private const val TRIM = "car-alert-trim"
