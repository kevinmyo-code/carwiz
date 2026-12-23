package app.otto.garage.leak

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.LeakingFluid
import kotlin.test.Test
import kotlin.test.assertEquals

class HondaClassicFluidLeaksTest {
    private fun spots(make: String, model: String, year: Int, liters: Double, fluid: LeakingFluid): List<String> =
        checkedFluidLeaks.forCar(CarDetails(make, model, year, Engine.Combustion(liters, cylinders = 4), Fuel.Gasoline))
            .filter { it.fluid == fluid }.map { it.part }

    @Test
    fun onlyTheOlderCivicGetsThePowerSteeringPumpSeal() {
        assertEquals(listOf("Power steering pump O-ring"), spots("Honda", "Civic SiR", 1993, 1.6, LeakingFluid.PowerSteeringFluid))
        assertEquals(emptyList(), spots("Honda", "Civic", 1998, 1.6, LeakingFluid.PowerSteeringFluid))
    }

    @Test
    fun onlyThe1994AndNewerIntegraGetsTheClutchMasterCylinder() {
        assertEquals(listOf("Clutch master cylinder"), spots("Acura", "Integra", 1998, 1.8, LeakingFluid.BrakeFluid))
        assertEquals(emptyList(), spots("Acura", "Integra", 1993, 1.8, LeakingFluid.BrakeFluid))
    }

    @Test
    fun theNextCivicGetsNoOilSpotOfTheOlderEngines() {
        assertEquals(emptyList(), spots("Honda", "Civic", 2001, 1.7, LeakingFluid.EngineOil))
    }
}
