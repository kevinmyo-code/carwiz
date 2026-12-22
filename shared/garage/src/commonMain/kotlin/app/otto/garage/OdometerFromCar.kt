package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.CarOdometer
import app.otto.obd.Reading

data class OdometerFromCar(val vin: Vin, val odometer: CarOdometer.Kilometres)

internal fun Scan.odometerFromCar(): OdometerFromCar? {
    val carsVin = vin ?: return null
    val odometer = (reads.odometer as? Reading.Read)?.value as? CarOdometer.Kilometres ?: return null
    return OdometerFromCar(carsVin, odometer)
}

internal fun Scan.odometerWithoutVin(): Boolean =
    (reads.odometer as? Reading.Read)?.value is CarOdometer.Kilometres && vin == null

val SavedCar.reportsNoOdometer: Boolean
    get() = (scans.lastOrNull()?.reads?.odometer as? Reading.Read)?.value == CarOdometer.NotSupported
