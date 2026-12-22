package app.otto.ios

import app.otto.garage.CarForm
import app.otto.model.Fuel

class CarDetailsFields(val make: String, val model: String, val year: String, val engine: String, val fuel: String?, val odometer: String) {
    internal constructor(form: CarForm) : this(form.make, form.model, form.year, form.engine, form.fuel?.name, form.odometer)

    internal fun form(): CarForm = CarForm(name = "", vin = "", make, model, year, engine, Fuel.entries.firstOrNull { it.name == fuel }, odometer)
}
