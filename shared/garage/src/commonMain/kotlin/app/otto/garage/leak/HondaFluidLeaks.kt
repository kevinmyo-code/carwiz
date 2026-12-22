package app.otto.garage.leak

import app.otto.garage.guide.EK9_TYPE_R
import app.otto.garage.guide.VALVE_COVER_OVERSPRAY_CARS
import app.otto.garage.playbook.acuraCar
import app.otto.garage.playbook.civicCar
import app.otto.garage.playbook.delSol
import app.otto.garage.playbook.hondaCar
import app.otto.model.LeakingFluid

internal val HONDA_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = VALVE_COVER_OVERSPRAY_CARS,
        look = "Look along the bottom edge of the valve cover on top of the engine, first at the end away from the drive belt, under the breather hose.",
        guide = "honda-valve-cover-oil-leak",
        source = "https://charm.li/Honda/2008/Civic%20Si%20L4-2.0L/Repair%20and%20Diagnosis/Technical%20Service%20Bulletins/Customer%20Interest/Engine%20-%20Oil%20Leaks%20At%20The%20Cylinder%20Head%20Cover/",
    ),
    FluidLeak(
        part = "VTEC solenoid gaskets",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(civicCar(1992..2000, 1.6), delSol(1993..1997, 1.6), EK9_TYPE_R, acuraCar("Integra", 1992..2001)),
        look = "On a VTEC engine, look at the VTEC solenoid by the distributor. Oil from it runs far down the engine and can look like an oil " +
            "pan or rear main seal leak.",
        guide = "honda-vtec-solenoid-gasket",
        source = "https://www.motor.com/magazine/pdfs/082010_04.pdf",
    ),
    FluidLeak(
        part = "Front crankshaft seal",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(hondaCar("Accord", 2003..2012, 2.4), hondaCar("CR-V", 2002..2012, 2.4)),
        look = "Look low at the drive belt end of the engine, around the crankshaft pulley, which is the lowest belt pulley.",
        guide = null,
        source = "https://8020automotive.com/the-3-most-common-honda-k24-engine-problems/",
    ),
)
