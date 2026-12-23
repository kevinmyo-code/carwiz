package app.otto.garage.model3d

import app.otto.garage.SavedCar
import app.otto.garage.playbook.CarMatch
import app.otto.model.BodyStyle
import app.otto.model.Cab
import app.otto.model.CarDetails

data class ReadyCar(val id: String, val of: CarMatch, val body: BodyStyle? = null, val cab: Cab? = null) {
    val file: String get() = "$id.glb"

    fun looksLike(car: CarDetails): Boolean = of.fits(car) && body.mayBe(car.build.body) && cab.mayBe(car.build.cab)

    private fun <T : Any> T?.mayBe(known: T?): Boolean = this == null || known == null || this == known
}

val readyCars: List<ReadyCar> = listOf(
    ReadyCar("jeep-cherokee-xj", CarMatch("Jeep", setOf("Cherokee"), 1997..2001)),
    ReadyCar("bmw-1-series-e82", CarMatch("BMW", setOf("128i"), 2008..2013), body = BodyStyle.Coupe),
    ReadyCar("ford-f-150-2015", CarMatch("Ford", setOf("F-150"), 2015..2017), cab = Cab.Crew),
    ReadyCar("mitsubishi-outlander-2019", CarMatch("Mitsubishi", setOf("Outlander"), 2019..2020)),
)

val SavedCar.readyCar: ReadyCar? get() = readyCars.firstOrNull { it.looksLike(details) }
