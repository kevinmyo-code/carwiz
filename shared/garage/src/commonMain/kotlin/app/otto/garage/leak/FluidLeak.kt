package app.otto.garage.leak

import app.otto.garage.playbook.CarMatch
import app.otto.model.CarDetails
import app.otto.model.LeakingFluid

data class FluidLeak(
    val part: String,
    val fluid: LeakingFluid,
    val cars: List<CarMatch>,
    val look: String,
    val guide: String?,
    val source: String,
) {
    init {
        require(part.isNotBlank()) { "a fluid leak names the part that leaks" }
        require(cars.isNotEmpty()) { "the $part leak names at least one car" }
        require(look.isNotBlank()) { "the $part leak says where to look" }
        require(source.startsWith("https://")) { "the $part leak links its source over https, not \"$source\"" }
    }

    fun fits(car: CarDetails): Boolean = cars.any { it.fits(car) }
}
