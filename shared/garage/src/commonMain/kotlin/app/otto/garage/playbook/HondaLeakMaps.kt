package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private fun leanCodeChart(car: String) =
    "https://charm.li/Honda/$car/Repair%20and%20Diagnosis/A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/" +
        "Testing%20and%20Inspection/P%20Code%20Charts/P0171/DTC%20Troubleshooting/"

internal val HONDA_LEAK_MAPS = listOf(
    VacuumLeakMap(
        family = HONDA_K20_K24,
        spots = listOf(
            LeakSpot("Air intake hose between the air filter box and the throttle body", LeakZone.AirIntakeBoot, "Bend the hose and look for cracks, mainly on the underside."),
            LeakSpot(
                "PCV valve or its hose",
                LeakZone.CrankcaseVent,
                "Wiggle the hose at idle and listen for an idle change. $PINCH_THE_PCV_HOSE",
            ),
            LeakSpot("Intake manifold gasket", LeakZone.IntakeManifoldGasket, MIST_WATER),
            LeakSpot("Brake booster or its vacuum line", LeakZone.BrakeBoosterHose, "Pump the brake at idle and watch the short-term fuel trim. A big spike points here."),
            LeakSpot("EVAP purge valve stuck open", LeakZone.EvapPurgeLine, "Pinch the purge hose at idle. If the short-term fuel trim falls to zero, the valve leaks."),
        ),
        source = OwnerReports(
            listOf(
                leanCodeChart("2008/CR-V%202WD%20L4-2.4L"),
                leanCodeChart("2008/Civic%20Si%20L4-2.0L"),
            ),
        ),
    ),
    VacuumLeakMap(
        family = HONDA_R18,
        spots = listOf(
            LeakSpot("Clean air intake hose, also called the intake boot", LeakZone.AirIntakeBoot, "Feel and look for cracks on the underside of the hose."),
            LeakSpot("PCV valve stuck open", LeakZone.CrankcaseVent, "Look for a cracked hose. $PINCH_THE_PCV_HOSE"),
            LeakSpot("Intake manifold gasket", LeakZone.IntakeManifoldGasket, MIST_WATER),
        ),
        source = OwnerReports(
            listOf(
                leanCodeChart("2008/Civic%20L4-1.8L"),
                "https://www.ifixit.com/Answers/View/737824/Car+%22Jerks%22+while+accelerating",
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
                "Check that the bolts are tight. $MIST_WATER",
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
        family = HONDA_J35,
        spots = listOf(
            LeakSpot(
                "Air intake hose from the air filter box to the throttle body",
                LeakZone.AirIntakeBoot,
                "Flex the hose and look for cracks in its folds, also on the underside.",
            ),
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, MIST_WATER),
            LeakSpot("PCV valve or its hose", LeakZone.CrankcaseVent, "Look for a cracked hose. $PINCH_THE_PCV_HOSE"),
            LeakSpot("Brake booster or its vacuum hose", LeakZone.BrakeBoosterHose, "Pump the brake at idle and watch the short-term fuel trim. A spike points here."),
        ),
        source = OwnerReports(
            listOf(
                leanCodeChart("2012/Pilot%202WD%20V6-3.5L"),
                leanCodeChart("2012/Odyssey%20V6-3.5L"),
            ),
        ),
    ),
)
