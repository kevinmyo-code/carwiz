package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.CarOdometer

data class OdometerFromCar(val vin: Vin, val odometer: CarOdometer.Kilometres)
