package app.otto.garage.model3d

import app.otto.garage.SavedCar
import app.otto.garage.playbook.CarMatch

data class ReadyCar(val id: String, val of: CarMatch) {
    val file: String get() = "$id.glb"
}

val readyCars: List<ReadyCar> = listOf(
    ReadyCar("jeep-cherokee-xj", CarMatch("Jeep", setOf("Cherokee"), 1997..2001)),
)

val SavedCar.readyCar: ReadyCar? get() = readyCars.firstOrNull { it.of.fits(details) }
