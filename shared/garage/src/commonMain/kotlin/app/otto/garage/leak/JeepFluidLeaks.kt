package app.otto.garage.leak

import app.otto.garage.guide.XJ_OIL_ADAPTER
import app.otto.garage.guide.XJ_SIX
import app.otto.garage.playbook.CarMatch
import app.otto.model.LeakingFluid

private const val XJ_OIL_LEAK_CHECK =
    "https://charm.li/Jeep/1999/Cherokee%204WD%20L6-4.0L%20VIN%20S/Repair%20and%20Diagnosis/Engine%2C%20Cooling%20and%20Exhaust/" +
        "Engine/Testing%20and%20Inspection/Component%20Tests%20and%20General%20Diagnostics/Diagnosis%20and%20Testing%20Procedures/" +
        "Checking%20For%20Oil%20Leaks/"

internal val JEEP_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = XJ_SIX,
        look = "Look along the edge of the valve cover on top of the engine, mostly at the back. Oil from here runs down to the bell housing " +
            "and looks like a rear main seal leak.",
        guide = "xj-find-oil-leak",
        source = XJ_OIL_LEAK_CHECK,
    ),
    FluidLeak(
        part = "Oil filter adapter seals",
        fluid = LeakingFluid.EngineOil,
        cars = XJ_OIL_ADAPTER,
        look = "Look low on the passenger side of the engine, where the oil filter screws on, for oil that runs down and back along the block.",
        guide = "xj-oil-filter-adapter",
        source = "https://www.cherokeeforum.com/how-tos/a/jeep-cherokee-1984-1996-how-to-repair-oil-filter-adapter-leak-399063",
    ),
    FluidLeak(
        part = "Oil pan gasket",
        fluid = LeakingFluid.EngineOil,
        cars = XJ_SIX,
        look = "Look from below along the edge of the oil pan, once the top of the engine is dry.",
        guide = "xj-find-oil-leak",
        source = XJ_OIL_LEAK_CHECK,
    ),
    FluidLeak(
        part = "Oil filter housing",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(
            CarMatch("Jeep", setOf("Wrangler"), 2012..2018, liters = 3.6),
            CarMatch("Jeep", setOf("Grand Cherokee"), 2011..2021, liters = 3.6),
        ),
        look = "Shine a bright light into the valley between the two cylinder banks, under the intake, and look for oil or coolant there or " +
            "down the back of the engine.",
        guide = "pentastar-oil-filter-housing",
        source = "https://8020automotive.com/chrysler-3-2-and-3-6-pentastar-oil-filter-housing-problem-guide/",
    ),
)
