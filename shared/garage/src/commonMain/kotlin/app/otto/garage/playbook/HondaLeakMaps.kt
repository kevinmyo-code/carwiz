package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

internal val HONDA_LEAK_MAPS = listOf(
    VacuumLeakMap(
        engine = "Honda K20 or K24",
        cars = listOf(
            CarMatch("Honda", setOf("CR-V"), 2002..2016, liters = 2.4),
            CarMatch("Honda", setOf("Accord"), 2003..2017, liters = 2.4),
            CarMatch("Honda", setOf("Element"), 2003..2011, liters = 2.4),
            CarMatch("Honda", setOf("Civic"), 2006..2011, liters = 2.0),
            CarMatch("Honda", setOf("Civic"), 2012..2015, liters = 2.4),
            CarMatch("Acura", setOf("TSX"), 2004..2014, liters = 2.4),
            CarMatch("Acura", setOf("CSX"), 2006..2011),
        ),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot("Air intake hose between the air filter box and the throttle body", LeakZone.AirIntakeBoot, "Bend the hose and look for cracks, mainly on the underside."),
            LeakSpot(
                "PCV hose, which runs under the intake manifold",
                LeakZone.CrankcaseVent,
                "Wiggle the hose at idle and listen for an idle change. Or pinch it and watch the short-term fuel trim drop.",
            ),
            LeakSpot(
                "Intake manifold plenum cracks and its gasket",
                LeakZone.IntakeManifoldGasket,
                "Look for hairline cracks at the seams, corners, bolt holes, and vacuum port nipples. Listen for a hiss.",
            ),
            LeakSpot("Brake booster or its vacuum line", LeakZone.BrakeBoosterHose, "Pump the brake at idle and watch the short-term fuel trim. A big spike points here."),
            LeakSpot("EVAP purge valve stuck open", LeakZone.EvapPurgeLine, "Pinch the purge hose at idle. If the short-term fuel trim falls to zero, the valve leaks."),
        ),
        source = OwnerReports(
            listOf(
                "https://www.go-parts.com/garage/obd-p0171-honda-cr-v-2007-2011-k24z1-2-4l",
                "https://www.go-parts.com/garage/obd-p0171-honda-accord-2013-2017",
                "https://www.go-parts.com/garage/engine-intake-manifold-honda-accord-honda-cr-v-acura-csx-2006-2011",
                "https://cartipsdaily.com/honda-p0171-code",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Honda R18",
        cars = listOf(CarMatch("Honda", setOf("Civic"), 2006..2015, liters = 1.8)),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot("Clean air intake hose, also called the intake boot", LeakZone.AirIntakeBoot, "Feel and look for cracks on the underside of the hose."),
            LeakSpot("PCV valve stuck open", LeakZone.CrankcaseVent, "Pull the valve and shake it. Look for a cracked hose."),
            LeakSpot(
                "Intake manifold gaskets, brittle on high mileage cars",
                LeakZone.IntakeManifoldGasket,
                "At idle, spray carb cleaner along the manifold edge and listen for an idle change.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://cartipsdaily.com/honda-p0171-code",
                "https://www.ifixit.com/Answers/View/737824/Car+%22Jerks%22+while+accelerating",
                "https://www.700r4transmissionhq.com/p0171-honda-civic/",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Honda J35",
        cars = listOf(
            CarMatch("Honda", setOf("Pilot"), 2009..2015, liters = 3.5),
            CarMatch("Honda", setOf("Accord"), 2013..2017, liters = 3.5),
            CarMatch("Honda", setOf("Odyssey"), 2011..2017, liters = 3.5),
            CarMatch("Honda", setOf("Ridgeline"), 2006..2014, liters = 3.5),
        ),
        layout = EngineLayout.V6,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Large rubber air intake hose from the air filter box to the throttle body. Cracks form in its folds.",
                LeakZone.AirIntakeBoot,
                "Flex the hose and look for cracks, mainly on the underside near the throttle body.",
            ),
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, "At idle, spray brake cleaner around the manifold gaskets and listen for an idle change."),
            LeakSpot("PCV valve hose", LeakZone.CrankcaseVent, "Look for a cracked hose. Shake the valve and listen for a rattle."),
            LeakSpot("Brake booster or its vacuum hose", LeakZone.BrakeBoosterHose, "Pump the brake at idle and watch the short-term fuel trim. A spike points here."),
        ),
        source = OwnerReports(
            listOf(
                "https://www.go-parts.com/garage/obd-p0171-honda-pilot-2009-2015-j35z4-3-5l",
                "https://www.go-parts.com/garage/obd-p0171-honda-accord-2013-2017",
            ),
        ),
    ),
)
