package app.otto.garage.leak

import app.otto.garage.playbook.ECOBOOST_35_F150
import app.otto.garage.playbook.FIRST_ECOBOOST_35_F150
import app.otto.garage.playbook.madeIn
import app.otto.model.LeakingFluid

internal val FORD_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Turbo coolant line fittings",
        fluid = LeakingFluid.Coolant,
        cars = FIRST_ECOBOOST_35_F150,
        look = "Look at the push-on coolant fittings at both turbos and at the back of the cylinder heads, and at the ground below them.",
        guide = null,
        source = "https://www.americantrucks.com/f150-turbo-coolant-line-upgrade-kit-a0228a.html",
    ),
    FluidLeak(
        part = "Oil pan seal",
        fluid = LeakingFluid.EngineOil,
        cars = ECOBOOST_35_F150.madeIn(2017..2018),
        look = "Look under the engine along the seam where the oil pan meets the block. Ford has a repair bulletin for this " +
            "on trucks built up to February 2018.",
        guide = null,
        source = "https://static.nhtsa.gov/odi/tsbs/2020/MC-10171915-0001.pdf",
    ),
)
