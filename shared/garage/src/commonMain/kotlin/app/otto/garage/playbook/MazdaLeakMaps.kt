package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

internal val MAZDA_LEAK_MAPS = listOf(
    VacuumLeakMap(
        engine = "Mazda BP 1.8, second generation Miata",
        cars = listOf(miata(1999..2003, liters = 1.8)),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Rubber intake hose between the air filter box and the throttle body",
                LeakZone.AirIntakeBoot,
                "With the engine off, bend the hose and look for a split, mainly on the underside. Check that both clamps are tight.",
            ),
            LeakSpot(
                "PCV valve and its hose",
                LeakZone.CrankcaseVent,
                "Pull the valve out and shake it. It should rattle. If it does not, replace it. Look for cracks in its hose.",
            ),
            LeakSpot(
                "Purge valve and the hose from it to the intake manifold",
                LeakZone.EvapPurgeLine,
                "Take the hose off at the purge valve and plug its open end, then start the engine. If it runs better, the purge valve is stuck open.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://www.mellens.net/mazda/Mazda-Miata-1999-2001.pdf",
                "https://forum.mx5oc.co.uk/t/p0171-fault-code/148084",
                "https://forum.mx5oc.co.uk/t/mk2-5-surging-dropping-under-load/115096",
            ),
        ),
    ),
)
