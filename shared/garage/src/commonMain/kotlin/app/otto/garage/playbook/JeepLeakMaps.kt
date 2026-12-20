package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

internal val JEEP_LEAK_MAPS = listOf(
    VacuumLeakMap(
        engine = "Jeep 4.0",
        cars = listOf(
            CarMatch("Jeep", setOf("Cherokee"), 1996..2001, liters = 4.0),
            CarMatch("Jeep", setOf("Wrangler"), 1997..2006, liters = 4.0),
            CarMatch("Jeep", setOf("Grand Cherokee"), 1999..2004, liters = 4.0),
        ),
        layout = EngineLayout.Inline6,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Brake booster check valve and the large hose from the intake to the booster",
                LeakZone.BrakeBoosterHose,
                "Pull the check valve and blow through it. Air should pass one way only.",
            ),
            LeakSpot(
                "Crankcase vent (CCV) elbow and line at the rear, where it runs to the intake manifold",
                LeakZone.CrankcaseVent,
                "Look for a cracked elbow or hose. Wiggle it at idle and listen for a change.",
            ),
            LeakSpot("Large bellows tube into the throttle body", LeakZone.AirIntakeBoot, "Look for cracks and check it is seated fully."),
            LeakSpot("Small vacuum hoses off the intake, mainly at their ends", LeakZone.SmallVacuumHoses, "Look for cracks, dry rot, and hoses slipped off their fittings."),
            LeakSpot(
                "Intake manifold gasket, and a loose rear manifold bolt",
                LeakZone.IntakeManifoldGasket,
                "At idle, spray carb cleaner along the manifold edge and listen for an idle change.",
            ),
            LeakSpot(
                "Throttle body gasket, where it bolts to the intake manifold",
                LeakZone.ThrottleBody,
                "At idle, spray carb cleaner at the throttle body base and listen for an idle change.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://naxja.org/threads/beginners-guide-to-hunting-down-a-vacuum-leak-101-bad-idle.1093870/",
                "https://jeepfixes.com/how-to-diagnose-a-jeep-vacuum-leak/",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Jeep 3.6 Pentastar",
        cars = listOf(
            CarMatch("Jeep", setOf("Wrangler", "Wrangler Unlimited"), 2012..2026, liters = 3.6),
            CarMatch("Jeep", setOf("Grand Cherokee"), 2011..2026, liters = 3.6),
        ),
        layout = EngineLayout.V6,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Intake manifold gaskets, which go hard and crack",
                LeakZone.IntakeManifoldGasket,
                "At idle, spray brake cleaner around the manifold sealing area and listen for an idle change.",
            ),
            LeakSpot(
                "PCV valve or its hose, at the back of a valve cover. Sources disagree on which side.",
                LeakZone.CrankcaseVent,
                "Listen for a whistle or hiss. Look for a cracked hose.",
            ),
            LeakSpot("Air intake tube, with hairline cracks that open under load", LeakZone.AirIntakeBoot, "Squeeze and bend the tube and look for cracks."),
            LeakSpot("Brake booster diaphragm", LeakZone.BrakeBoosterHose, "Pinch the booster hose at idle. If the short-term fuel trim drops at once, the booster leaks."),
            LeakSpot("EVAP purge valve stuck open", LeakZone.EvapPurgeLine, "Pinch the purge hose at idle. If the short-term fuel trim returns to normal, the valve leaks."),
        ),
        source = OwnerReports(
            listOf(
                "https://www.go-parts.com/garage/obd-p0171-jeep-grand-cherokee-2014-2021",
                "https://sparrowcar.com/blog/3-6-pentastar-pcv-valve-location-symptoms-and-replacement/",
            ),
        ),
    ),
)
