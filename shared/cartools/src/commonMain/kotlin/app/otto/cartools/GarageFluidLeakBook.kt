package app.otto.cartools

import app.otto.garage.guide.RepairGuides
import app.otto.garage.leak.FluidLeaks
import app.otto.model.CarDetails
import app.otto.voice.FluidLeakBook
import app.otto.voice.FluidLeakFacts

class GarageFluidLeakBook(private val leaks: FluidLeaks, private val guides: RepairGuides) : FluidLeakBook {
    override fun forCar(car: CarDetails): List<FluidLeakFacts> {
        val fitting = guides.forCar(car).map { it.id }
        return leaks.forCar(car).map { FluidLeakFacts(it.part, it.fluid, it.look, it.guide?.takeIf(fitting::contains)) }
    }
}
