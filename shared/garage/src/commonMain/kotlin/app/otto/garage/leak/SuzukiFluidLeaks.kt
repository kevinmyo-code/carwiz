package app.otto.garage.leak

import app.otto.garage.playbook.ZC31S
import app.otto.model.LeakingFluid

internal val SUZUKI_FLUID_LEAKS = listOf(
    FluidLeak(
        part = "Spark plug hole gaskets",
        fluid = LeakingFluid.EngineOil,
        cars = ZC31S,
        look = "Lift the ignition coils off and look down each spark plug well. Oil in a well usually comes from old, hard gaskets under the " +
            "valve cover, and it leaves no drip on the ground. It can cause a misfire.",
        guide = null,
        source = "https://ameblo.jp/imae-motors/entry-12680081222.html",
    ),
)
