package app.otto.garage.leak

import app.otto.garage.playbook.CarMatch
import app.otto.model.Fuel
import app.otto.model.LeakingFluid

private fun f150With35(years: IntRange) = CarMatch("Ford", setOf("F-150"), years, liters = 3.5, fuel = Fuel.Gasoline)

internal val FORD_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Turbo coolant line fittings",
        fluid = LeakingFluid.Coolant,
        cars = listOf(f150With35(2015..2016)),
        look = "On the EcoBoost, look at the push-on coolant fittings at the turbos, passenger side first, and at the ground under that turbo.",
        guide = null,
        source = "https://www.ford-trucks.com/forums/1773485-2016-f-150-3-5-ecoboost-turbo-coolant-leak.html",
    ),
    FluidLeak(
        part = "Oil pan seal",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(f150With35(2017..2018)),
        look = "On the EcoBoost, look under the engine along the seam where the oil pan meets the block. Ford has a repair bulletin for this " +
            "on trucks built up to February 2018.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2020/MC-10171915-0001.pdf",
    ),
)
