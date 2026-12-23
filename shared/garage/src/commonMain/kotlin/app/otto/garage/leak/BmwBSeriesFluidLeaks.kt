package app.otto.garage.leak

import app.otto.garage.playbook.B46_B48_CARS
import app.otto.garage.playbook.B58_CARS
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
    FluidLeak(
        part = "Coolant vent line at the cylinder head",
        fluid = LeakingFluid.Coolant,
        cars = B46_B48_CARS.named("230i", "430i").madeIn(2017..2019) + B46_B48_CARS.named("330i").madeIn(2017..2018),
        look = "Follow the thin plastic hose from the coolant tank to the cylinder head, and look for white crust, wetness, or a cracked coupling at the head. " +
            "BMW replaces it for free on cars built from April 4, 2015 to October 1, 2018, as a service action.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2022/MC-10214256-9999.pdf",
    ),
    FluidLeak(
        part = "Breathing line from the cylinder head to the coolant tank",
        fluid = LeakingFluid.Coolant,
        cars = B46_B48_CARS.named("530i").madeIn(2017..2019),
        look = "Follow the thin plastic line from the cylinder head to the coolant tank, and look for a cracked connector, crust, or drips. " +
            "BMW extended the warranty on it to 10 years or 120,000 miles on the cars it lists by VIN, so ask a dealer first.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2025/MC-11018561-0001.pdf",
    ),
    FluidLeak(
        part = "Oil return line at the turbo",
        fluid = LeakingFluid.EngineOil,
        cars = B46_B48_CARS.named("230i", "330i", "430i", "530i", "X3").madeIn(2017..2018),
        look = "With the engine cold, look at the turbo where the oil return line bolts to it, for oil at the joint. BMW found that the gasket there can be fitted upside down. " +
            "The fix is a new line, gasket, and O-ring, with the gasket's raised bead toward the line.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2017/MC-10136710-9999.pdf",
    ),
    FluidLeak(
        part = "Heater hose at the steering shaft",
        fluid = LeakingFluid.Coolant,
        cars = B58_CARS.named("540i").madeIn(2017..2018) + B58_CARS.named("740i", "740Li").madeIn(2016..2018),
        look = "On the driver's side, look where the heater hose passes the steering shaft, for a worn spot or wet coolant. A noise when you turn the wheel fits this too. " +
            "BMW adds a bracket that holds the hose away, and replaces a worn hose.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2018/MC-10138384-9999.pdf",
    ),
    FluidLeak(
        part = "Quick connectors on the coolant hoses, in deep cold",
        fluid = LeakingFluid.Coolant,
        cars = (B46_B48_CARS + B58_CARS).named("X3", "X4", "X5", "X7").madeIn(2018..2019),
        look = "If it leaks only at 5 degrees Fahrenheit or colder, look at the push-on connectors of the coolant hoses for wet or dried coolant. The O-rings inside don't seal in that cold. " +
            "BMW found this on cars built up to March 31, 2019, and replaces the hoses.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2020/MC-10176366-9999.pdf",
    ),
)
