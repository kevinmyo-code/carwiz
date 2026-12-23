package app.otto.garage.leak

import app.otto.garage.guide.PENTASTAR_JEEPS
import app.otto.garage.guide.XJ_OIL_ADAPTER
import app.otto.garage.guide.XJ_SIX
import app.otto.model.LeakingFluid

private fun pentastarOilFilterHousing(fluid: LeakingFluid) = FluidLeak(
    part = "Oil filter housing",
    fluid = fluid,
    cars = PENTASTAR_JEEPS,
    look = "Shine a bright light into the valley between the two cylinder banks, under the intake, and look for oil or coolant there or " +
        "down the back of the engine.",
    guide = "pentastar-oil-filter-housing",
    source = "https://8020automotive.com/chrysler-3-2-and-3-6-pentastar-oil-filter-housing-problem-guide/",
)

internal val JEEP_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = XJ_SIX,
        look = "Look along the edge of the valve cover on top of the engine, mostly at the back. Oil from here runs down to the bell housing " +
            "and looks like a rear main seal leak.",
        guide = "xj-valve-cover-gasket",
        source = "https://www.cherokeeforum.com/f2/rear-main-seal-oil-filter-adapter-question-257548",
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
        source = "https://www.cherokeeforum.com/f2/common-4-0-oil-leak-points-126890/",
    ),
    pentastarOilFilterHousing(LeakingFluid.EngineOil),
    pentastarOilFilterHousing(LeakingFluid.Coolant),
)
