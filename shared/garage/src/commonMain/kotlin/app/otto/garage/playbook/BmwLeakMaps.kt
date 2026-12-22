package app.otto.garage.playbook

import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private const val CARB_CLEANER_AT_MANIFOLD = "At idle, spray carb cleaner along the manifold edge and listen for an idle change."
private const val BOOST_LEAK_TEST = "Boost leak test."

internal val BMW_LEAK_MAPS = listOf(
    VacuumLeakMap(
        family = BMW_M54,
        spots = listOf(
            LeakSpot("Crankcase vent (CCV) valve and its hoses", LeakZone.CrankcaseVent, "At idle, listen for a hiss from under the intake manifold. The lower oil return hose often perishes."),
            LeakSpot("Intake boot between the airflow sensor and the throttle body", LeakZone.AirIntakeBoot, "Look for cracks on the underside of the boot."),
            LeakSpot("DISA intake valve O-ring", LeakZone.IntakeRunnerValve, "At idle, spray carb cleaner around the DISA valve. An idle change marks the leak."),
            LeakSpot("Intake manifold gaskets, which shrink with age", LeakZone.IntakeManifoldGasket, CARB_CLEANER_AT_MANIFOLD),
            LeakSpot("Oil filler cap O-ring", LeakZone.OilFillerCap, "Check the cap's rubber ring for cracks or flattening."),
            LeakSpot("Brake booster check valve and hose", LeakZone.BrakeBoosterHose, "Look for cracks in the hose. Listen for a hiss near the booster."),
        ),
        source = OwnerReports(
            listOf(
                "https://catatwo.github.io/e46vault/problems/vacuum-leaks",
                "https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54",
                "https://bmwtuning.co/m54-engine-problems/",
            ),
        ),
    ),
    VacuumLeakMap(
        family = BMW_N52,
        spots = listOf(
            LeakSpot(
                "Crankcase vent (PCV) diaphragm built into the valve cover",
                LeakZone.ValveCoverVent,
                "At idle, loosen the oil cap. Strong suction, or an idle that smooths with the cap off, points here. Listen for a whistle near the valve cover that changes with rpm.",
            ),
            LeakSpot("Intake boots", LeakZone.AirIntakeBoot, "Squeeze the boots and look for cracks."),
            LeakSpot("DISA valve seals", LeakZone.IntakeRunnerValve, "At idle, spray carb cleaner around the DISA valve and listen for an idle change."),
            LeakSpot("Oil cap seal", LeakZone.OilFillerCap, "Check the cap's rubber seal for cracks or flattening."),
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, CARB_CLEANER_AT_MANIFOLD),
            LeakSpot("Brake booster hose", LeakZone.BrakeBoosterHose, "Look for cracks. Listen for a hiss near the booster."),
        ),
        source = OwnerReports(
            listOf(
                "https://bmwinsights.com/bmw-n52-rough-idle-causes/",
                "https://bmwinsights.com/bmw-n52-pcv-failure-symptoms/",
            ),
        ),
    ),
    VacuumLeakMap(
        family = BMW_N54_N55,
        spots = listOf(
            LeakSpot("Plastic charge pipe, which splits", LeakZone.ChargePipe, "Look for cracks along the pipe. Run a boost leak test with a tester."),
            LeakSpot("Intercooler connections and O-rings", LeakZone.Intercooler, "$BOOST_LEAK_TEST Listen for a hiss at the intercooler joints."),
            LeakSpot("Diverter valves with a torn diaphragm", LeakZone.ChargePipe, "$BOOST_LEAK_TEST Listen for a hiss at each diverter valve."),
            LeakSpot("PCV check valve in the valve cover", LeakZone.ValveCoverVent, "$BOOST_LEAK_TEST Air escaping inside the valve cover points here."),
            LeakSpot("Charge pipe to throttle body joint, and the throttle body gasket", LeakZone.ThrottleBody, "$BOOST_LEAK_TEST Listen at the throttle body."),
            LeakSpot(
                "Small vacuum lines to the boost canisters, solenoids, wastegates, and diverter valves",
                LeakZone.SmallVacuumHoses,
                "Look for cracked lines. Cracks can be hard to spot.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://www.turnermotorsport.com/p-641167-n54-turbo-boost-leak-tester/",
                "https://www.turnermotorsport.com/p-60287176-turbo-boost-leak-testers-single-turbo-boost-leak-tester-n55-bmw-f30-f32-f33-f34/",
                "https://www.torquecars.com/bmw/n55-problems.php",
                "https://g42.bimmerpost.com/forums/showthread.php?p=16811900",
            ),
        ),
    ),
    VacuumLeakMap(
        family = BMW_B58,
        spots = listOf(
            LeakSpot(
                "Charge pipe connections and clamps",
                LeakZone.ChargePipe,
                "Listen for a hiss or whistle under boost. A sound in the engine bay points to the charge pipe or throttle body. Look for loose clamps and oil residue.",
            ),
            LeakSpot(
                "Intercooler couplers and end tanks",
                LeakZone.Intercooler,
                "A sound near the front bumper points here. With the undertray off, look for a split coupler or loose clamp.",
            ),
            LeakSpot("Throttle body seal", LeakZone.ThrottleBody, "Smoke or pressure test, listening at the throttle body."),
            LeakSpot("Vacuum and pressure reference lines", LeakZone.SmallVacuumHoses, "Look for cracked or loose lines."),
            LeakSpot("PCV system built into the valve cover", LeakZone.ValveCoverVent, "Listen for a whistle near the valve cover. Rough running with no other cause points here."),
        ),
        source = OwnerReports(
            listOf(
                "https://bmwinsights.com/bmw-340i-boost-leak-symptoms/",
                "https://bmwinsights.com/bmw-b58-common-problems/",
            ),
        ),
    ),
)
