package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private val EVAP_PURGE_VALVE_BROKEN_INSIDE = LeakSpot(
    "EVAP purge valve that has broken inside",
    LeakZone.EvapPurgeLine,
    "Listen for loud clicking at the valve. With the engine warm and idling, close off its line to the engine. If the short-term fuel trim falls back toward zero, the valve leaks.",
)

internal val BMW_LEAK_MAPS = listOf(
    VacuumLeakMap(
        family = BMW_M54,
        spots = listOf(
            LeakSpot("Crankcase vent (CCV) valve and its hoses", LeakZone.CrankcaseVent, "At idle, listen for a hiss from under the intake manifold. The lower oil return hose often perishes."),
            LeakSpot("Intake boot between the airflow sensor and the throttle body", LeakZone.AirIntakeBoot, "Look for cracks on the underside of the boot."),
            LeakSpot("DISA intake valve O-ring", LeakZone.IntakeRunnerValve, MIST_WATER),
            LeakSpot("Intake manifold gaskets, which shrink with age", LeakZone.IntakeManifoldGasket, "Mist water along the manifold edge the same way."),
            LeakSpot("Oil filler cap O-ring", LeakZone.OilFillerCap, "Check the cap's rubber ring for cracks or flattening."),
            LeakSpot("Brake booster check valve and hose", LeakZone.BrakeBoosterHose, "Look for cracks in the hose. Listen for a hiss near the booster."),
        ),
        source = OwnerReports(
            listOf(
                "https://www.zhpmafia.com/forums/archive/index.php/t-8303.html",
                "https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54",
            ),
        ),
    ),
    VacuumLeakMap(
        family = BMW_N52,
        spots = listOf(
            LeakSpot(
                "Crankcase vent (PCV) diaphragm, built into a plastic valve cover",
                LeakZone.ValveCoverVent,
                "At idle, ease the oil cap off. Light suction is normal. A cap that is hard to pull off points here. So does a whistle near the valve cover. An early car with a metal cover has a separate valve.",
            ),
            LeakSpot("Intake boots", LeakZone.AirIntakeBoot, "Squeeze the boots and look for cracks."),
            LeakSpot("Oil cap seal", LeakZone.OilFillerCap, "Check the cap's rubber seal for cracks or flattening."),
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, "Smoke test along the manifold edge. This engine holds little vacuum at idle, so a spray test can miss a leak."),
        ),
        source = OwnerReports(
            listOf(
                "https://g42.bimmerpost.com/forums/showthread.php?p=27157512",
                "https://www.motor.com/magazinepdfs/102010_02.pdf",
            ),
        ),
    ),
    VacuumLeakMap(
        family = BMW_N54_N55,
        spots = listOf(
            LeakSpot("Plastic charge pipe, which splits", LeakZone.ChargePipe, "Look for cracks along the pipe. $BOOST_LEAK_TEST"),
            LeakSpot("Intercooler connections and O-rings", LeakZone.Intercooler, "In the boost leak test, listen for a hiss at the intercooler joints."),
            LeakSpot("Diverter valves with a torn diaphragm", LeakZone.ChargePipe, "In the boost leak test, listen for a hiss at each diverter valve."),
            LeakSpot("PCV check valve in the valve cover", LeakZone.ValveCoverVent, "In the boost leak test, air escaping inside the valve cover points here."),
            LeakSpot(
                "Charge pipe to throttle body joint, and the throttle body gasket",
                LeakZone.ThrottleBody,
                "In the boost leak test, listen at the throttle body.",
            ),
            LeakSpot(
                "Small vacuum lines to the wastegates, and on the N54 also to the boost canisters and diverter valves",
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
                "Charge pipe connections and clamps, from the turbo to the throttle body",
                LeakZone.ChargePipe,
                "With the engine cold and off, pull on the pipe at the turbo. Look for a loose clamp, a crack, or oil residue. A hiss with weak boost points here.",
            ),
            LeakSpot(
                "Crankcase vent valve, a rubber diaphragm built into the valve cover",
                LeakZone.ValveCoverVent,
                "Listen for a high whistle under the engine cover at idle. Blue or white smoke after a cold start points here too.",
            ),
            EVAP_PURGE_VALVE_BROKEN_INSIDE,
        ),
        source = OwnerReports(
            listOf(
                "https://static.nhtsa.gov/odi/tsbs/2023/MC-10245365-0001.pdf",
                "https://static.nhtsa.gov/odi/tsbs/2020/MC-10176363-9999.pdf",
                "https://www.b58racing.com/guides/b58-common-problems",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "BMW B46 or B48",
        cars = B46_B48_CARS,
        layout = EngineLayout.Inline4,
        turbo = true,
        spots = listOf(
            LeakSpot(
                "Charge pipe and its couplers, from the turbo to the throttle body",
                LeakZone.ChargePipe,
                "With the engine cold and off, look for a crack, a loose clamp, or an oily ring at each joint. A loud whoosh with a sudden loss of power points here, most of all on a tuned car.",
            ),
            LeakSpot(
                "Crankcase vent valve, built into the valve cover",
                LeakZone.ValveCoverVent,
                "Look for oil around the oil filler cap, and a burnt oil smell after you park. Wipe the cap and its neck clean first, because spilled oil there looks the same.",
            ),
            EVAP_PURGE_VALVE_BROKEN_INSIDE,
        ),
        source = OwnerReports(
            listOf(
                "https://www.rpmtuning.pro/blogs/news/bmws-b48-the-common-problems",
                "https://motronix.net/blog/bmw-charge-pipe-failure-n20-b48-n55-b58/",
                "https://static.nhtsa.gov/odi/tsbs/2020/MC-10176363-9999.pdf",
                "https://archive.org/download/BMWTechnicalTrainingDocuments/ST1508%20F48%20Complete%20Vehicle/02_B46%20Engine.pdf",
            ),
        ),
    ),
)
