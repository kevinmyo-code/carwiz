package app.otto.garage

import app.otto.model.CarDetails

internal enum class ToldField(val wire: String, val copied: (from: CarDetails, onto: CarDetails) -> CarDetails) {
    Make("make", { from, onto -> onto.copy(make = from.make) }),
    Model("model", { from, onto -> onto.copy(model = from.model) }),
    Year("year", { from, onto -> onto.copy(year = from.year) }),
    Engine("engine", { from, onto -> onto.copy(engine = from.engine) }),
    Fuel("fuel", { from, onto -> onto.copy(fuel = from.fuel) }),
    Build("build", { from, onto -> onto.copy(build = from.build) }),
    ;

    fun of(details: CarDetails): CarPiece.Told? = CarPiece.Told(this, copied(details, CarDetails.None)).takeIf { it.details != CarDetails.None }
}
