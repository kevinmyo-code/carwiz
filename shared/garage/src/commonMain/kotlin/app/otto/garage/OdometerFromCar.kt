package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.CarOdometer
import app.otto.obd.Reading

data class OdometerFromCar(val vin: Vin, val odometer: CarOdometer.Kilometres)

internal fun Scan.odometerFromCar(): OdometerFromCar? {
    val vin = (reads.vin as? Reading.Read)?.value ?: return null
    val odometer = (reads.odometer as? Reading.Read)?.value as? CarOdometer.Kilometres ?: return null
    return OdometerFromCar(vin, odometer)
}

internal fun Scan.odometerWithoutVin(): Boolean =
    (reads.odometer as? Reading.Read)?.value is CarOdometer.Kilometres && reads.vin !is Reading.Read

val SavedCar.reportsNoOdometer: Boolean
    get() = (scans.lastOrNull()?.reads?.odometer as? Reading.Read)?.value == CarOdometer.NotSupported
