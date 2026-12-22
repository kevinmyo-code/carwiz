package app.otto.garage.playbook

import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private val ECOBOOST_SPOTS = listOf(
    LeakSpot(
        "Intercooler silicone boots, which join the hard charge pipes to the intercooler and intake manifold",
        LeakZone.Intercooler,
        "$BOOST_LEAK_TEST Soapy water on a boot bubbles at a leak. With the pressure off, flex each boot and look for cracks.",
    ),
    LeakSpot(
        "Charge pipe joints: turbo to pipe, pipe to intercooler, intercooler to intake manifold",
        LeakZone.ChargePipe,
        "Check each clamp is tight. In the boost leak test, listen for a hiss at each joint.",
    ),
    LeakSpot("Intercooler core, which a stone can puncture", LeakZone.Intercooler, "Look for damaged fins. In the boost leak test, listen for a hiss at the core."),
    LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, "Smoke test, or listen for a hiss at idle around the manifold."),
    LeakSpot("Vacuum hoses, or a stuck PCV valve", LeakZone.CrankcaseVent, "Look for cracked or loose hoses. Listen for a hiss at idle."),
    LeakSpot("Throttle body gasket", LeakZone.ThrottleBody, "Listen for a hiss at the throttle body."),
)

private fun leanCodePageOf2012(car: String) =
    "https://charm.li/Ford/2012/$car/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/" +
        "Testing%20and%20Inspection/Initial%20Inspection%20and%20Diagnostic%20Overview/" +
        "Adaptive%20Fuel%20Diagnostic%20Trouble%20Code%20%28DTC%29%20Diagnostic%20Techniques/"

private val ECOBOOST_SOURCE = OwnerReports(
    listOf(
        "https://apextechnation.com/articles/ford-f150-ecoboost-p0299-turbo-underboost",
        leanCodePageOf2012("F%20150%202WD%20V6-3.5L%20Turbo"),
        leanCodePageOf2012("Taurus%20AWD%20V6-3.5L%20Turbo"),
    ),
)

internal val FORD_LEAK_MAPS = listOf(
    VacuumLeakMap(FORD_ECOBOOST_TRUCK, ECOBOOST_SPOTS, ECOBOOST_SOURCE),
    VacuumLeakMap(FORD_ECOBOOST_CAR, ECOBOOST_SPOTS, ECOBOOST_SOURCE),
    VacuumLeakMap(
        family = FORD_COYOTE,
        spots = listOf(
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, MIST_WATER),
            LeakSpot(
                "PCV hose, or a stuck PCV valve",
                LeakZone.CrankcaseVent,
                "Look for a cracked or loose hose between the valve cover and the intake manifold. Listen for a hiss there at idle.",
            ),
            LeakSpot("Air intake tube between the airflow sensor and the throttle body", LeakZone.AirIntakeBoot, "Look for cracks or a loose clamp."),
            LeakSpot(
                "Brake booster hose",
                LeakZone.BrakeBoosterHose,
                "Listen for a hiss near the booster. Watch fuel trims while you press the brake. Skip this on an F-150 from 2021, which has an electric booster.",
            ),
        ),
        source = OwnerReports(listOf(leanCodePageOf2012("Mustang%20V8-5.0L%20VIN%20F"), leanCodePageOf2012("F%20150%202WD%20V8-5.0L"))),
    ),
    VacuumLeakMap(
        family = FORD_TRITON,
        spots = listOf(
            LeakSpot(
                "PCV hose rubber elbow, where it meets the intake manifold",
                LeakZone.CrankcaseVent,
                "Feel the elbow for tears or dry rot. Listen for a hiss there.",
            ),
            LeakSpot(
                "Brake booster or its hose",
                LeakZone.BrakeBoosterHose,
                "Check the hose is on. Watch fuel trims while you press the brake. A jump points to the booster.",
            ),
            LeakSpot("Vacuum line that came loose or off", LeakZone.SmallVacuumHoses, "Look for loose, cracked, or disconnected lines, also at the back of the engine."),
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, MIST_WATER),
        ),
        source = OwnerReports(
            listOf(
                "https://troubleshootmyvehicle.com/ford/4.6L-5.4L/troubleshooting-p0171-and-p0174-page-3",
                "https://charm.li/Ford/2006/F%20150%202WD%20Pickup%20V8-5.4L%20VIN%205/Repair%20and%20Diagnosis/Powertrain%20Management/Computers%20and%20Control%20Systems/Testing%20and%20Inspection/Initial%20Inspection%20and%20Diagnostic%20Overview/Diagnostic%20Strategies/Adaptive%20Fuel%20DTC%20Diagnostic%20Techniques/",
            ),
        ),
    ),
)
