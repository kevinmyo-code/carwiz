package app.otto.voice

import app.otto.car.carCode
import app.otto.garage.DriveAlert
import app.otto.garage.DriveLimits
import app.otto.model.Units
import app.otto.obd.CodeKind
import kotlin.math.roundToInt

fun DriveAlert.toCarAlert(units: Units): CarAlert = when (this) {
    is DriveAlert.Overheating -> CarAlert.HotEngine(degrees(celsius, units), degrees(DriveLimits.HOT_FROM_CELSIUS, units), units.temperature)
    is DriveAlert.NewCodes -> CarAlert.NewCodes(codes.map { NewCarCode(carCode(it.code), pending = it.kind == CodeKind.Pending) })
    is DriveAlert.LongTrimMoved -> CarAlert.TrimMoved(bank.number, from, to)
    is DriveAlert.TrimTotalBeyond -> CarAlert.TrimBeyond(bank.number, total, DriveLimits.TRIM_TOTAL_FOR)
    DriveAlert.CarWentSilent -> CarAlert.CarSilent(DriveLimits.SILENT_FOR)
}

private fun degrees(celsius: Double, units: Units): Int = units.temperature.fromCelsius(celsius).roundToInt()
