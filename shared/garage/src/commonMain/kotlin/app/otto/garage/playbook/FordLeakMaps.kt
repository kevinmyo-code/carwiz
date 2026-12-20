package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.Fuel
import app.otto.model.Induction
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

internal val FORD_LEAK_MAPS = listOf(
    VacuumLeakMap(
        engine = "Ford 3.5 EcoBoost",
        cars = listOf(
            CarMatch("Ford", setOf("F-150"), 2011..2014, liters = 3.5, fuel = Fuel.Gasoline),
            CarMatch("Ford", setOf("F-150"), 2015..2017, liters = 3.5, induction = Induction.Turbocharged),
            CarMatch("Ford", setOf("F-150"), 2018..2026, liters = 3.5, fuel = Fuel.Gasoline),
            CarMatch("Ford", setOf("Expedition"), 2015..2026, liters = 3.5),
            CarMatch("Ford", setOf("Taurus", "Explorer"), 2010..2019, liters = 3.5, induction = Induction.Turbocharged),
        ),
        layout = EngineLayout.V6,
        turbo = true,
        spots = listOf(
            LeakSpot(
                "Intercooler silicone boots, which join the hard charge pipes to the intercooler and intake manifold",
                LeakZone.ChargePipe,
                "Boost leak test. While pressurized, flex each boot to open hidden cracks.",
            ),
            LeakSpot(
                "Charge pipe joints: turbo to pipe, pipe to intercooler, intercooler to intake manifold",
                LeakZone.ChargePipe,
                "Boost leak test. Listen and feel at each joint. Check each clamp is tight.",
            ),
            LeakSpot("Intercooler core, which a stone can puncture", LeakZone.ChargePipe, "Boost leak test. Look for damaged fins on the core."),
            LeakSpot("Cracked plastic intake manifold", LeakZone.IntakeManifoldGasket, "Smoke test, or listen for a hiss at idle around the manifold."),
            LeakSpot("Vacuum hoses or PCV system", LeakZone.CrankcaseVent, "Look for cracked hoses. Listen for a hiss at idle."),
            LeakSpot("Throttle body gasket", LeakZone.ThrottleBody, "Listen for a hiss at the throttle body."),
        ),
        source = OwnerReports(
            listOf(
                "https://apextechnation.com/articles/ford-f150-ecoboost-p0299-turbo-underboost",
                "https://www.go-parts.com/garage/obd-p2282-ford-taurus-2010-2019-3-5l-ecoboost",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Ford 5.0 Coyote",
        cars = listOf(
            CarMatch("Ford", setOf("Mustang"), 2011..2026, liters = 5.0),
            CarMatch("Ford", setOf("F-150"), 2011..2026, liters = 5.0),
        ),
        layout = EngineLayout.V8,
        turbo = false,
        spots = listOf(
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, "At idle, spray brake cleaner along the gasket edge and listen for an idle change."),
            LeakSpot(
                "PCV hoses at the back of the intake manifold and on the driver side valve cover",
                LeakZone.CrankcaseVent,
                "Look for cracked or loose hoses. Listen for a hiss near the driver side valve cover.",
            ),
            LeakSpot(
                "PCV valve inside the valve cover, with a failed diaphragm",
                LeakZone.CrankcaseVent,
                "Block the PCV inlet at the intake manifold. If fuel trims fall toward zero, the valve cover PCV leaks.",
            ),
            LeakSpot("Air intake tube between the airflow sensor and the throttle body", LeakZone.AirIntakeBoot, "Look for cracks or a loose clamp."),
            LeakSpot("Brake booster hose", LeakZone.BrakeBoosterHose, "Listen for a hiss near the booster. Watch fuel trims while you press the brake."),
            LeakSpot("Intake runner control (IMRC) shafts at the rear of the manifold, 2018 and later", LeakZone.IntakeRunnerValve, "Smoke test around the IMRC shafts."),
        ),
        source = OwnerReports(
            listOf(
                "https://www.go-parts.com/garage/obd-p0174-ford-mustang-2015-2023-coyote-5-0l",
                "https://www.go-parts.com/garage/obd-p0171-ford-f-150-2018-2020-5-0l-coyote",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "Ford 5.4 Triton",
        cars = listOf(
            CarMatch("Ford", setOf("F-150"), 2004..2010, liters = 5.4),
            CarMatch("Ford", setOf("Expedition"), 2005..2014, liters = 5.4),
        ),
        layout = EngineLayout.V8,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "PCV hose rubber elbow at the back of the intake manifold, near the firewall on the driver side",
                LeakZone.CrankcaseVent,
                "Feel the elbow for tears or dry rot. Listen for a hiss there.",
            ),
            LeakSpot(
                "Brake booster hose at the rear of the intake manifold. On 2004 and 2005 it has no clamp and can fall off.",
                LeakZone.BrakeBoosterHose,
                "Check the hose is on. Watch fuel trims while you press the brake. A jump points to the booster.",
            ),
            LeakSpot("Vacuum line at the back of the engine that came off", LeakZone.SmallVacuumHoses, "Look for disconnected lines at the back of the engine."),
            LeakSpot(
                "Intake manifold gaskets",
                LeakZone.IntakeManifoldGasket,
                "With the engine cold, start it and spray carb cleaner along the gaskets. An rpm change marks the leak. Do not spray a hot engine.",
            ),
            LeakSpot("Cracked or porous plastic intake manifold", LeakZone.IntakeManifoldGasket, "Smoke test. A clue is trims that improve as the engine warms."),
        ),
        source = OwnerReports(
            listOf(
                "https://www.go-parts.com/garage/obd-p0171-ford-f-150-2004-2008-5-4l-3v",
                "https://troubleshootmyvehicle.com/ford/4.6L-5.4L/troubleshooting-p0171-and-p0174-page-3",
            ),
        ),
    ),
)
