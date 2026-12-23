package app.otto.cartools

import app.otto.garage.guide.checkedRepairGuides
import app.otto.garage.leak.checkedFluidLeaks
import app.otto.model.CarDetails
import app.otto.model.LeakingFluid
import app.otto.voice.FluidLeakFacts
import app.otto.voice.words

data class LeakCheckFluid(val fluid: LeakingFluid, val name: String, val signs: String, val warning: String, val places: List<FluidLeakFacts>)

private val leakBook = GarageFluidLeakBook(checkedFluidLeaks, checkedRepairGuides)

fun leakCheck(details: CarDetails): List<LeakCheckFluid> {
    val places = leakBook.forCar(details).groupBy { it.fluid }
    return LeakingFluid.entries.map { fluid ->
        val words = fluid.words
        LeakCheckFluid(fluid, words.spoken.capitalized(), words.signs.capitalized(), words.warning, places[fluid].orEmpty())
    }
}
