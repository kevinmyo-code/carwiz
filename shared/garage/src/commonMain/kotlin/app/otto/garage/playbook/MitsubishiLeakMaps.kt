package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

internal val MITSUBISHI_LEAK_MAPS: List<VacuumLeakMap> = listOf(
    VacuumLeakMap(
        engine = "Mitsubishi 4B11T",
        cars = listOf(evoX(2008..2015)) + ralliart(2009..2015),
        layout = EngineLayout.Inline4,
        turbo = true,
        spots = listOf(
            LeakSpot(
                "Intercooler hoses, at every clamp between the turbo, the intercooler, and the throttle body",
                LeakZone.ChargePipe,
                "With the engine off, feel each joint for oil mist and try to turn it by hand. Each hose must sit fully on, with its clamp tight.",
            ),
            LeakSpot(
                "Turbo bypass valve, its hose back to the intake, and its thin vacuum hose",
                LeakZone.SmallVacuumHoses,
                "Check that both hoses are on and not split. With the valve off, a hand pump on its nipple should hold about 15 inches of vacuum.",
            ),
            LeakSpot(
                "Intake hose between the air cleaner and the turbo, with its breather hose",
                LeakZone.AirIntakeBoot,
                "Squeeze the hose and look for splits, and check that the breather hose is pushed on.",
            ),
            LeakSpot("Rocker cover PCV hose to the intake manifold", LeakZone.CrankcaseVent, "Look for a cracked or loose hose. Wiggle it at idle and listen for a change."),
            LeakSpot("Brake booster vacuum hose at the intake manifold", LeakZone.BrakeBoosterHose, "Look for cracks and listen for a hiss that changes with the brake pedal."),
            LeakSpot("Purge valve on the intake manifold and its hose", LeakZone.EvapPurgeLine, "Pinch the purge hose at idle. If the fuel trim falls back toward zero, the valve leaks."),
            LeakSpot(
                "Intake manifold gasket",
                LeakZone.IntakeManifoldGasket,
                "At idle, spray short bursts of carb cleaner along the gasket edge and listen for an idle change. Keep it away from the turbo and exhaust.",
            ),
        ),
        source = OwnerReports(
            listOf("https://roadraceengineering.com/evo/tech/manual/Manual%202010%20EVO%20X/10_GS41EVO_MMNA_SM/GR00003200-15.pdf"),
        ),
    ),
    VacuumLeakMap(
        engine = "Mitsubishi 2.4 4B12",
        cars = listOf(outlander(2008..2013, liters = 2.4), lancerAndSportback(2009..2015, liters = 2.4)),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Intake manifold gaskets, one ring per cylinder",
                LeakZone.IntakeManifoldGasket,
                "At idle, spray short bursts of carb cleaner where the manifold meets the head and listen for an idle change.",
            ),
            LeakSpot("Rocker cover PCV hose", LeakZone.CrankcaseVent, "Look for a cracked or loose hose. Wiggle it at idle and listen for a change."),
            LeakSpot("Brake booster vacuum hose", LeakZone.BrakeBoosterHose, "Look for cracks and listen for a hiss that changes with the brake pedal."),
            LeakSpot(
                "Purge valve on the intake manifold, its O-ring, and its hose",
                LeakZone.EvapPurgeLine,
                "Pinch the purge hose at idle. If the fuel trim falls back toward zero, the valve leaks.",
            ),
            LeakSpot("Air cleaner intake hose into the throttle body", LeakZone.AirIntakeBoot, "Squeeze the hose, look for cracks, and check both clamps."),
        ),
        source = OwnerReports(
            listOf(
                "https://workshop-manuals.com/mitsubishi/outlander_2wd/l4-2.4l_(4b12)/engine_cooling_and_exhaust/engine/intake_manifold/component_information/service_and_repair/removal_and_installation/",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Mitsubishi 3.0 V6 6B31",
        cars = listOf(outlander(2007..2013, liters = 3.0)),
        layout = EngineLayout.V6,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Intake plenum gasket, under the big manifold on top of the engine",
                LeakZone.IntakeManifoldGasket,
                "At idle, spray short bursts of carb cleaner along the plenum's lower edge and listen for an idle change.",
            ),
            LeakSpot(
                "Vacuum hoses to the small vacuum tank and the variable intake valve",
                LeakZone.IntakeRunnerValve,
                "Follow the thin hoses from the tank to the solenoid. Look for one that is split or off its fitting.",
            ),
            LeakSpot("Purge hoses and the purge valve at the plenum", LeakZone.EvapPurgeLine, "Pinch the purge hose at idle. If the fuel trim falls back toward zero, the valve leaks."),
            LeakSpot("Blow-by hose from the valve cover to the plenum", LeakZone.CrankcaseVent, "Look for a cracked or loose hose. Wiggle it at idle and listen for a change."),
            LeakSpot("Other vacuum hoses that plug into the plenum", LeakZone.SmallVacuumHoses, "Look for cracks, hard ends, and hoses slipped off."),
        ),
        source = OwnerReports(
            listOf(
                "https://workshop-manuals.com/mitsubishi/outlander_2wd/v6-3.0l_(6b31)/powertrain_management/fuel_delivery_and_air_induction/intake_air_plenum/component_information/service_and_repair/page_3343/",
            ),
        ),
    ),
)
