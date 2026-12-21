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
            CarMatch("Honda", setOf("Civic Si"), 2006..2011, liters = 2.0),
            civicTypeR(2006..2011),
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
        engine = "Honda B-series or D-series 1.6 or 1.8",
        cars = listOf(
            civicCar(1992..2000, 1.6),
            civicTypeR(1997..2000),
            delSol(1993..1997, 1.6),
            CarMatch("Acura", setOf("Integra"), 1996..2001, liters = 1.8),
        ),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Air intake hose between the air filter box and the throttle body",
                LeakZone.AirIntakeBoot,
                "Check that both clamps are tight. Flex the hose and look for cracks.",
            ),
            LeakSpot(
                "PCV valve, its rubber grommet, and the hose to the intake manifold",
                LeakZone.CrankcaseVent,
                "At idle, pinch the hose between the valve and the manifold. The valve should click. If it does not, look for a cracked grommet, then replace the valve.",
            ),
            LeakSpot(
                "Intake manifold gasket, or manifold bolts that have worked loose",
                LeakZone.IntakeManifoldGasket,
                "Check that the bolts are tight. At idle, mist a little water where the manifold meets the head and listen for the idle to change.",
            ),
            LeakSpot(
                "Brake booster or its vacuum hose",
                LeakZone.BrakeBoosterHose,
                "With the engine off, take the hose off the manifold and plug the port. Start the engine. If the idle settles, the booster or its hose leaks.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/Powertrain%20Management/Emission%20Control%20Systems/Positive%20Crankcase%20Ventilation/Positive%20Crankcase%20Ventilation%20Valve/Testing%20and%20Inspection/",
                "https://charm.li/Honda/2000/Civic%20Si%202Dr%20Coupe%20L4-1595cc%201.6L%20DOHC%20%28VTEC%29%20MFI/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0505/",
                "https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/fluctuating-idle-issue-3074634/",
                "https://honda-tech.com/forums/honda-civic-del-sol-1992-2000-1/undetected-vacuum-leak-3337761-printthread/",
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
