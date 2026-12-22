package app.otto.garage.leak

import app.otto.model.CarDetails

class FluidLeaks(val all: List<FluidLeak>) {
    fun forCar(car: CarDetails): List<FluidLeak> = all.filter { it.fits(car) }
}

val checkedFluidLeaks = FluidLeaks(
    BMW_FLUID_LEAKS + BMW_CLASSIC_FLUID_LEAKS + BMW_B_SERIES_FLUID_LEAKS +
        FORD_FLUID_LEAKS + HONDA_FLUID_LEAKS + HONDA_CLASSIC_FLUID_LEAKS + JEEP_FLUID_LEAKS +
        MAZDA_FLUID_LEAKS + MITSUBISHI_FLUID_LEAKS + NISSAN_FLUID_LEAKS,
        FORD_FLUID_LEAKS + HONDA_FLUID_LEAKS + JEEP_FLUID_LEAKS +
        MAZDA_FLUID_LEAKS + MITSUBISHI_FLUID_LEAKS + NISSAN_FLUID_LEAKS + SUZUKI_FLUID_LEAKS,
)
