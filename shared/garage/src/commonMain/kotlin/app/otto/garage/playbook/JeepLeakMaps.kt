package app.otto.garage.playbook

import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private fun pentastarPage(path: String) = "https://charm.li/Jeep/2012/Wrangler%20V6-3.6L/Repair%20and%20Diagnosis/$path"

internal val JEEP_LEAK_MAPS = listOf(
    VacuumLeakMap(
        family = JEEP_4_0,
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
            LeakSpot("Intake manifold gasket, and a loose rear manifold bolt", LeakZone.IntakeManifoldGasket, MIST_WATER),
            LeakSpot(
                "Throttle body gasket, where it bolts to the intake manifold",
                LeakZone.ThrottleBody,
                "Mist water at the throttle body base the same way.",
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
        family = JEEP_PENTASTAR,
        spots = listOf(
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, MIST_WATER),
            LeakSpot(
                "PCV valve or its hose, on the passenger side valve cover",
                LeakZone.CrankcaseVent,
                "Listen for a whistle or hiss. Look for a cracked hose.",
            ),
            LeakSpot("EVAP purge valve stuck open", LeakZone.EvapPurgeLine, "Pinch the purge hose at idle. If the short-term fuel trim returns to normal, the valve leaks."),
        ),
        source = OwnerReports(
            listOf(
                pentastarPage("Engine%2C%20Cooling%20and%20Exhaust/Engine/Intake%20Manifold/Testing%20and%20Inspection/"),
                pentastarPage("Powertrain%20Management/Emission%20Control%20Systems/Positive%20Crankcase%20Ventilation/Positive%20Crankcase%20Ventilation%20Valve/Description%20and%20Operation/Positive%20Crankcase%20Ventilation%20%28PCV%29%20Valve%20-%20Operation/"),
                pentastarPage("A%20L%20L%20%20Diagnostic%20Trouble%20Codes%20%28%20DTC%20%29/Testing%20and%20Inspection/P%20Code%20Charts/P0441/"),
            ),
        ),
    ),
)
