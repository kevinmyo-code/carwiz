package app.otto.garage

import app.otto.model.DistanceUnit
import app.otto.model.OdometerCheck
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.checkOdometer
import app.otto.obd.CarOdometer
import kotlin.time.Instant

internal fun carReading(odometer: CarOdometer, at: Instant): OdometerReading? {
    val kilometres = odometer as? CarOdometer.Kilometres ?: return null
    val miles = DistanceUnit.Kilometres.toMiles(kilometres.value)
    if (miles.value == 0 || checkOdometer(miles, last = null, at) == OdometerCheck.FirstReadingTooHigh) return null
    return OdometerReading(miles, at, OdometerSource.Car)
}
