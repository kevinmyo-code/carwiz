package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.Induction
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private const val BENT_EGR_HOSE =
    "Pull it off and look for a split or a soft spot. Fit one molded with the bend, since a plain hose folds shut."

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
                "Short bent hose between the EGR valve and the back pressure valve beside it",
                LeakZone.SmallVacuumHoses,
                BENT_EGR_HOSE,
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
                "https://forums.nicoclub.com/ka24de-egr-system-t147253.html",
                "https://forums.nicoclub.com/ka24de-idle-problems-after-loading-the-motor-t498255.html",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Nissan KA24DE, 1995-1998",
        cars = listOf(CarMatch("Nissan", setOf("240SX", "240SX S14", "S14 240SX", "S14"), 1995..1998, liters = 2.4)),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, MIST_WATER),
            LeakSpot(
                "Gasket under the EGR valve, where it bolts to the intake",
                LeakZone.IntakeManifoldGasket,
                "Look for soot around the base. A smoke test shows this one best.",
            ),
            LeakSpot(
                "Short bent hose between the EGR valve and the back pressure valve beside it",
                LeakZone.SmallVacuumHoses,
                BENT_EGR_HOSE,
            ),
            LeakSpot(
                "PCV valve at the breather separator, and its hoses",
                LeakZone.CrankcaseVent,
                "At idle, pull the valve loose from the separator. A good one hisses and pulls hard on your finger. Check the hoses for splits.",
            ),
            LeakSpot(
                "Small vacuum hoses and rubber caps on the intake manifold and the throttle body",
                LeakZone.SmallVacuumHoses,
                "Look for kinked hoses and torn caps on unused ports. A torn cap is easy to miss.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://forums.nicoclub.com/error-code-p0171-t109711.html",
                "https://forums.nicoclub.com/need-help-with-diagnstic-code-t260555.html",
                "https://charm.li/Nissan-Datsun/1998/240SX%20L4-2.4L%20%28KA24DE%29/Repair%20and%20Diagnosis/Powertrain%20Management/Emission%20Control%20Systems/Positive%20Crankcase%20Ventilation/Testing%20and%20Inspection/",
                "https://forums.nicoclub.com/90-hatch-with-96-ka-rough-idle-t444843.html",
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
                "Hot pipe couplers, between the turbo and the intercooler",
                LeakZone.ChargePipe,
                "Check for a pipe that slid off or hangs low, and for oil inside the coupler. $BOOST_LEAK_TEST",
            ),
            LeakSpot(
                "Intercooler couplers and its upper mounts",
                LeakZone.Intercooler,
                "Look for a broken mount, which lets the pipe drop off, and try to twist each coupler by hand.",
            ),
            LeakSpot(
                "Couplers from the intercooler to the throttle body",
                LeakZone.ChargePipe,
                "Check that each clamp sits behind the raised lip of the pipe. A pipe with no lip keeps popping off.",
            ),
            LeakSpot(
                "Rubber hose to the idle air valve, between the upper and lower intake manifold",
                LeakZone.SmallVacuumHoses,
                "Feel for a cracked or loose hose with the engine off, then listen for a hiss there at idle.",
            ),
        ),
        source = OwnerReports(
            listOf(
                "https://forums.nicoclub.com/s13-sr20det-issues-t532419.html",
                "https://forums.nicoclub.com/redtop-won-t-accelerate-t177399.html",
                "https://forums.nicoclub.com/pipe-from-turbo-to-intercooler-popped-off-now-i-have-vaccum-of-20-t262147.html",
                "https://forums.nicoclub.com/dead-miss-on-1-cylinder-t380901.html",
            ),
        ),
    ),
)
