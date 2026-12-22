package app.otto.garage.leak

import app.otto.garage.guide.CVT_8
import app.otto.garage.playbook.evoX
import app.otto.garage.playbook.lancer
import app.otto.garage.playbook.lancerAndSportback
import app.otto.garage.playbook.outlander
import app.otto.garage.playbook.outlanderSport
import app.otto.garage.playbook.ralliart
import app.otto.model.LeakingFluid

internal val MITSUBISHI_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Valve cover gasket",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(lancer(2008..2017), outlander(2008..2013, liters = 2.4), outlanderSport(2011..2021)),
        look = "Look along the edge of the valve cover on top of the engine, and down the side of the engine below it.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2021/MC-10191961-0001.pdf",
    ),
    FluidLeak(
        part = "Rocker cover seal",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(outlander(2014..2016, liters = 2.4)),
        look = "The rocker cover is the cover on top of the engine. Look along its edge, and down the side of the engine below it.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2016/SB-10091428-0335.pdf",
    ),
    FluidLeak(
        part = "Front crankshaft oil seal",
        fluid = LeakingFluid.EngineOil,
        cars = listOf(evoX(2008..2011), lancerAndSportback(2008..2011), outlander(2008..2011, liters = 2.4)) + ralliart(2008..2011),
        look = "Look low at the drive belt end of the engine, around and behind the crankshaft pulley, which is the lowest belt pulley.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2016/SB-10091466-0335.pdf",
    ),
    FluidLeak(
        part = "Transmission water hose",
        fluid = LeakingFluid.Coolant,
        cars = CVT_8,
        look = "Look at the coolant hose on the automatic transmission, at the clamp on its end.",
        guide = "outlander-cvt-water-hose",
        source = "https://static.nhtsa.gov/odi/tsbs/2020/MC-10179518-0001.pdf",
    ),
)
