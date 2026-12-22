package app.otto.garage.leak

import app.otto.garage.playbook.B46_B48_CARS
import app.otto.garage.playbook.FIRST_B58_CARS
import app.otto.garage.playbook.madeIn
import app.otto.garage.playbook.named
import app.otto.model.LeakingFluid

private val B46_B48_HOUSING_LEAK_CARS =
    B46_B48_CARS.named("330i", "430i") + B46_B48_CARS.named("530i", "X3", "X4", "Z4").madeIn(2020..2026)

private val B58_TURBO_CLAMP_CARS =
    FIRST_B58_CARS.named("M240i", "340i", "440i", "540i", "740i", "740Li").madeIn(2016..2018)

internal val BMW_B_SERIES_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Oil filter housing",
        fluid = LeakingFluid.Coolant,
        cars = B46_B48_HOUSING_LEAK_CARS,
        look = "Look around the plastic oil filter housing on the engine, under the filter cap, for wet or dried coolant, and watch the level, because it can drop fast. " +
            "On 2020 and newer cars BMW fixes this with new gaskets and a small insert, not a whole housing.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2026/MC-11026946-0001.pdf",
    ),
    FluidLeak(
        part = "Turbo band clamp",
        fluid = LeakingFluid.EngineOil,
        cars = B58_TURBO_CLAMP_CARS,
        look = "Look at the bottom of the turbo for oil near the round clamp that holds its two halves together. BMW found this on engines built up to September 2017.",
        guide = "b58-turbo-clamp-oil-leak",
        source = "https://static.nhtsa.gov/odi/tsbs/2019/MC-10153738-9999.pdf",
    ),
    FluidLeak(
        part = "Oil filter housing",
        fluid = LeakingFluid.EngineOil,
        cars = FIRST_B58_CARS,
        look = "Look around the tall black plastic oil filter housing, toward the back of the engine on the driver's side, for oil. The plastic gets brittle and cracks with age.",
        guide = null,
        source = "https://theautopian.com/how-a-plastic-part-on-bmws-b58-engine-can-turn-an-oil-change-into-a-3000-repair",
    ),
    FluidLeak(
        part = "Oil filter housing",
        fluid = LeakingFluid.Coolant,
        cars = FIRST_B58_CARS,
        look = "Look around the tall black plastic oil filter housing, toward the back of the engine on the driver's side, for coolant. The plastic gets brittle and cracks with age.",
        guide = null,
        source = "https://theautopian.com/how-a-plastic-part-on-bmws-b58-engine-can-turn-an-oil-change-into-a-3000-repair",
    ),
)
