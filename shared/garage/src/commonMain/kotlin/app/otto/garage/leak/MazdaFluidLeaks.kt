package app.otto.garage.leak

import app.otto.garage.playbook.miata
import app.otto.model.LeakingFluid

private const val OIL_LEAK_GUIDE = "https://www.mazdamotorsports.com/2020/04/02/miata-engine-oil-leaks-guide/"

internal val MAZDA_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(miata(1990..2005)),
        look = "Look along the edge of the valve cover on top of the engine, and around the oil filler cap.",
        guide = null,
        source = OIL_LEAK_GUIDE,
    ),
    FluidLeak(
        part = "Cam angle sensor O-ring",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(miata(1990..1997)),
        look = "Look at the back of the cylinder head by the firewall, under the cam angle sensor. This leak runs down the back of the engine " +
            "and looks like a rear main seal leak.",
        guide = "miata-cam-angle-sensor-o-ring",
        source = "https://www.miata.net/garage/cas_oring.html",
    ),
    FluidLeak(
        part = "Front cam and crankshaft seals",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(miata(1990..2005)),
        look = "Look at the front of the engine, low down, for oil that comes out from under the timing belt covers.",
        guide = null,
        source = OIL_LEAK_GUIDE,
    ),
    FluidLeak(
        part = "Radiator top tank",
        fluid = LeakingFluid.Coolant,
        cars = listOf(miata(1990..2005)),
        look = "Look at the plastic top of the radiator for cracks or dried coolant. Black plastic is healthy, and brown plastic is brittle and can burst.",
        guide = null,
        source = "https://www.miata.net/garage/Checking%20Out%20a%20Used%20Miata%20-%20Update%202018.pdf",
    ),
)
