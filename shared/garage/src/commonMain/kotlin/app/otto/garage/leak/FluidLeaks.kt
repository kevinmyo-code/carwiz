package app.otto.garage.leak

import app.otto.model.CarDetails

class FluidLeaks(val all: List<FluidLeak>) {
    fun forCar(car: CarDetails): List<FluidLeak> = all.filter { it.fits(car) }
}

val checkedFluidLeaks = FluidLeaks(BMW_FLUID_LEAKS)
