package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.LeakingFluid

interface FluidLeakBook {
    fun forCar(car: CarDetails): List<FluidLeakFacts>
}

data class FluidLeakFacts(val part: String, val fluid: LeakingFluid, val look: String, val guide: String?)
