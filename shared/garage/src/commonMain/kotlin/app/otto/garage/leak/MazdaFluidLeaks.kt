package app.otto.garage.leak

import app.otto.garage.playbook.miata
import app.otto.model.LeakingFluid

private const val MAZDA_1996_BULLETINS =
    "https://charm.li/Mazda/1996/MX-5%20Miata%20L4-1.8L%20DOHC/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/All%20Technical%20Service%20Bulletins"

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
        source = OIL_LEAK_GUIDE,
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
        part = "Oil pressure switch",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(miata(1995..1996)),
        look = "Look on the right side of the engine beside the oil filter for a small sensor with one wire and wet oil around it. A leaking " +
            "switch can also light the oil light or drop the oil gauge to L. If either happens, stop the engine and check the oil level first.",
        guide = null,
        source = "$MAZDA_1996_BULLETINS/Oil%20Pressure%20Switch%20-%20Oil%20Leaks%2FOil%20Lamp%20ON/",
    ),
    FluidLeak(
        part = "Drive belt tensioner",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(miata(2016..2019)),
        look = "Look at the front of the engine for oil on the damper of the drive belt tensioner. A rattle from the engine bay often comes with it.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2023/MC-10238663-0001.pdf",
    ),
    FluidLeak(
        part = "Radiator top tank",
        fluid = LeakingFluid.Coolant,
        cars = listOf(miata(1990..2005)),
        look = "Look at the plastic top of the radiator for cracks or dried coolant. Black plastic is healthy, and brown plastic is brittle and can burst.",
        guide = null,
        source = "https://www.miata.net/garage/Checking%20Out%20a%20Used%20Miata%20-%20Update%202018.pdf",
    ),
    FluidLeak(
        part = "Water pump",
        fluid = LeakingFluid.Coolant,
        cars = listOf(miata(2004..2020)),
        look = "Look at the small hole in the body of the water pump. A green stain there is normal and is no reason to replace the pump. " +
            "A build-up of crystals means the pump is leaking.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2019/MC-10169537-0001.pdf",
    ),
)
