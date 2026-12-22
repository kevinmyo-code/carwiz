package app.otto.voice

import app.otto.model.CarDetails

class FakeFluidLeakBook(private val leaks: List<FluidLeakFacts>) : FluidLeakBook {
    val asked = mutableListOf<CarDetails>()

    override fun forCar(car: CarDetails): List<FluidLeakFacts> = leaks.also { asked += car }
}

object NoFluidLeaks : FluidLeakBook {
    override fun forCar(car: CarDetails): List<FluidLeakFacts> = error("check_fluid_leak is not set up in this test")
}
