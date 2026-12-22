package app.otto.garage.leak

import app.otto.garage.playbook.N52_1_AND_3_SERIES
import app.otto.garage.playbook.N52_CARS
import app.otto.model.LeakingFluid

internal val BMW_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = N52_CARS,
        look = "Look along the edge of the valve cover on top of the engine, and down the side of the head below it. " +
            "Oil that drips toward the exhaust side burns there, so you smell it.",
        guide = "n52-valve-cover-gasket",
        source = "https://g42.bimmerpost.com/forums/showthread.php?p=22245892",
    ),
    FluidLeak(
        part = "Oil filter housing gasket",
        fluid = LeakingFluid.EngineOil,
        cars = N52_CARS,
        look = "Look at the front of the engine, on the timing cover and around the alternator, for oil and grime. " +
            "If the drive belt is wet with oil, do not drive the car, because the belt can slip off and get pulled into the front crank seal.",
        guide = "n52-oil-filter-housing-gasket",
        source = "https://www.fcpeuro.com/blog/how-to-fix-a-leaky-oil-filter-housing-on-an-n51-n52-n54-or-n55-engine",
    ),
    FluidLeak(
        part = "Electric water pump and thermostat",
        fluid = LeakingFluid.Coolant,
        cars = N52_1_AND_3_SERIES,
        look = "Look low at the front of the engine, from below, around the water pump and the thermostat bolted to it. " +
            "The splash shield under the engine can catch the drip and hide it.",
        guide = "n52-water-pump-thermostat",
        source = "https://g42.bimmerpost.com/forums/showthread.php?p=30793747",
    ),
)
