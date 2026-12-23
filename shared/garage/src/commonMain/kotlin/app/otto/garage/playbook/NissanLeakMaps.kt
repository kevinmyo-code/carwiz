package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.Induction
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private val SR20DET_CARS = listOf(
    CarMatch("Nissan", setOf("240SX", "240SX S13", "S13 240SX", "S13"), 1989..1994, liters = 2.0),
    CarMatch("Nissan", setOf("Silvia", "Silvia S13", "S13 Silvia"), 1991..1993, liters = 2.0, induction = Induction.Turbocharged),
    CarMatch("Nissan", setOf("180SX", "180SX S13", "S13 180SX"), 1991..1998, liters = 2.0, induction = Induction.Turbocharged),
)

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
                "Large hose from the idle air valve's metal pipe, at the front of the upper intake manifold, to the intake pipe",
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
                MIST_WATER,
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://www.nicoclub.com/?p=4862",
                "https://forums.nicoclub.com/vacuum-leak-issue-t171446.html",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Nissan SR20DET",
        cars = SR20DET_CARS,
        layout = EngineLayout.Inline4,
        turbo = true,
        spots = listOf(
            LeakSpot(
                "Couplers and pipe between the turbo and the intercooler",
                LeakZone.ChargePipe,
                "Check for a pipe that slid off or hangs low, and for a loose clamp. $BOOST_LEAK_TEST",
            ),
            LeakSpot(
                "Couplers at the intercooler",
                LeakZone.Intercooler,
                "With the engine off and cool, try to twist each coupler by hand. A good one does not move.",
            ),
            LeakSpot(
                "Couplers and pipe from the intercooler to the throttle body",
                LeakZone.ChargePipe,
                "Look for a split coupler, a loose clamp, or a pipe that slid off. A pipe that comes right off can make the engine stall.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://www.240sxforums.com/threads/sr20det-problems-help.97424/",
                "https://www.240sxforums.com/threads/sr20det-no-boost-bogging-horribly.105786/",
                "https://turboboostleaktesters.com/how-to-boost-leak-test/",
            ),
        ),
    ),
)
