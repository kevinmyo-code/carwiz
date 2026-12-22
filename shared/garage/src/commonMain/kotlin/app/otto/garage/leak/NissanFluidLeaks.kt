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
    FluidLeak(
        part = "Oil pressure switch",
        fluid = LeakingFluid.EngineOil,
        cars = S13_KA24E,
        look = "Look beside the oil filter for the small oil pressure switch. Clean the area, run the engine briefly, and see if oil comes from " +
            "the switch or the filter. Nissan found that the switch itself can fail and leak, so it is not always the filter. Its fix adds an adapter under the switch.",
        guide = null,
        source = "https://charm.li/Nissan-Datsun/1989/240SX%20L4-2389cc%202.4L%20SOHC%20MFI%20%28KA24E%29/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Oil%20Leaks%20From%20Oil%20Filter%20Area/",
    ),
    FluidLeak(
        part = "Clutch slave cylinder",
        fluid = LeakingFluid.BrakeFluid,
        cars = S13_KA24E + KA24DE,
        look = "On a manual car, look at the side of the gearbox where the slave cylinder pushes the clutch lever. Fluid at its rubber boot " +
            "means that the seal inside leaks. A torn boot that is dry is not a leak. The clutch pedal goes soft or stays down, and the reservoir empties.",
        guide = "240sx-clutch-bleed",
        source = "https://www.240sxforums.com/threads/help-is-my-clutch-slave-cylinder-broken.134499/",
    ),
    FluidLeak(
        part = "Clutch master cylinder",
        fluid = LeakingFluid.BrakeFluid,
        cars = S13_KA24E + KA24DE,
        look = "On a manual car, look around the clutch master cylinder on the firewall, and inside the car above the clutch pedal, " +
            "where the fluid can run down.",
        guide = "240sx-clutch-bleed",
        source = "https://www.240sxforums.com/threads/clutch-problem-slave-cylinder.93145/",
    ),
)
