package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

internal val NISSAN_LEAK_MAPS: List<VacuumLeakMap> = listOf(
    VacuumLeakMap(
        engine = "Nissan KA24DE",
        cars = listOf(CarMatch("Nissan", setOf("240SX", "240SX S13", "S13 240SX", "S13"), 1991..1994, liters = 2.4)),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Charcoal canister purge line, on the underside of the lower intake manifold, near the heater hose pipe",
                LeakZone.EvapPurgeLine,
                "Check it is connected or plugged. Left open, it makes the idle very high.",
            ),
            LeakSpot(
                "PCV hose, from the underside of the upper intake manifold to the box on the block below the throttle body",
                LeakZone.CrankcaseVent,
                "Feel for a hose that slipped off or went soft. Listen for a hiss at idle.",
            ),
            LeakSpot(
                "Large hose from the idle air valve, at the back of the intake manifold, toward the intake pipe",
                LeakZone.ThrottleBody,
                "Pinch it at idle. If a high idle drops, the extra air comes through the idle valve.",
            ),
            LeakSpot(
                "Small metal vacuum tubes and their rubber hoses along the front of the intake manifold",
                LeakZone.SmallVacuumHoses,
                "Look for an open tube after old emissions parts were removed. Every unused one needs a plug.",
            ),
            LeakSpot(
                "Intake manifold gaskets, at the head and where the upper half meets the lower",
                LeakZone.IntakeManifoldGasket,
                "At idle, mist a little water along each joint and listen for an idle change.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://www.nicoclub.com/?p=4862",
                "https://forums.nicoclub.com/vacuum-leak-issue-t171446.html",
            ),
        ),
    ),
)
