package app.otto.garage.leak

import app.otto.garage.guide.KA24DE
import app.otto.garage.guide.S13_KA24E
import app.otto.model.LeakingFluid

internal val NISSAN_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = KA24DE,
        look = "Look along the edge of the valve cover on top of the engine, and for oil that drips down the engine block below it. Oil can " +
            "also get into the spark plug tubes.",
        guide = null,
        source = "https://8020automotive.com/nissan-ka24de-engine-guide/",
    ),
    FluidLeak(
        part = "Front crankshaft seal",
        fluid = LeakingFluid.EngineOil,
        cars = S13_KA24E + KA24DE,
        look = "Look at the front of the engine behind the crankshaft pulley. The pulley throws the oil around, so the alternator and the " +
            "crossmember can be wet too.",
        guide = null,
        source = "https://forums.nicoclub.com/common-oil-leaks-t122319.html",
    ),
)
