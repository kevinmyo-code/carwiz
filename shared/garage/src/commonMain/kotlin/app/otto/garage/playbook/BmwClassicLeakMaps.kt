package app.otto.garage.playbook

import app.otto.model.EngineLayout
import app.otto.model.LeakSpot
import app.otto.model.LeakZone

private const val INTAKE_MANIFOLD_ARTICLE =
    "https://www.pelicanparts.com/bmw/techarticles/101-Projects-12-Intake-Manifold/101-Projects-12-Intake-Manifold.htm"
private const val SMOKE_AT_GASKET = "Have a shop feed smoke into the intake and look for wisps along the gasket edge."

internal val BMW_CLASSIC_LEAK_MAPS = listOf(
    VacuumLeakMap(
        engine = "BMW M52 or S52",
        cars = E36_SIXES + E36_M3,
        layout = EngineLayout.Inline6,
        turbo = false,
        spots = listOf(
            LeakSpot("Intake boot between the airflow sensor and the throttle body", LeakZone.AirIntakeBoot, "Take the boot off and flex it. The cracks hide in the folds."),
            LeakSpot("Throttle body gasket", LeakZone.ThrottleBody, SMOKE_AT_GASKET),
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, SMOKE_AT_GASKET),
            LeakSpot("Crankcase breather hoses", LeakZone.CrankcaseVent, "Check that each hose is tight at both ends and free of cracks. Oil inside the intake boot can point here."),
        ),
        source = OwnerReports(listOf(INTAKE_MANIFOLD_ARTICLE)),
    ),
    VacuumLeakMap(
        engine = "BMW M44",
        cars = M44_FOURS,
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot("Crankcase vent valve and its hose", LeakZone.CrankcaseVent, "Feel the hose for soft or split rubber."),
            LeakSpot("Rubber tubing around the idle control valve", LeakZone.SmallVacuumHoses, "Look for tubing that is crumbling or loose at the clamps."),
            LeakSpot("DISA valve diaphragm", LeakZone.IntakeRunnerValve, "Take the valve out and check its rubber diaphragm for a tear."),
            LeakSpot("Small vacuum lines at the fuel injectors", LeakZone.SmallVacuumHoses, "These are hard to see. A smoke test finds them."),
        ),
        source = OwnerReports(
            listOf(
                "https://bimmersport.co.nz/topic/65287-m44-engine-vacuum-leak-help",
                "https://www.unixnerd.co.uk/m42.html",
                "https://www.bimmerforums.com/forum/showthread.php?p=28711977",
            ),
        ),
    ),
    VacuumLeakMap(
        engine = "BMW M52TU",
        cars = E46_M52TU,
        layout = EngineLayout.Inline6,
        turbo = false,
        spots = listOf(
            LeakSpot("Crankcase vent (CCV) valve and its hoses", LeakZone.CrankcaseVent, "At idle, listen for a hiss from under the intake manifold. The lower return hose often splits."),
            LeakSpot("Intake boots between the airflow sensor and the throttle body", LeakZone.AirIntakeBoot, "Look for dry rot and tears on both boots, and check that the vacuum hose connector is pushed in."),
            LeakSpot("DISA intake valve O-ring", LeakZone.IntakeRunnerValve, "Take the valve out and check its O-ring for flat spots."),
            LeakSpot("Throttle body gasket", LeakZone.ThrottleBody, SMOKE_AT_GASKET),
            LeakSpot("Intake manifold gaskets", LeakZone.IntakeManifoldGasket, SMOKE_AT_GASKET),
        ),
        source = OwnerReports(
            listOf(
                "https://www.fcpeuro.com/blog/how-to-replace-a-bmw-330xi-pcv-system-m52tu-and-m54",
                "https://www.pelicanparts.com/BMW/techarticles/BMW-3-Series-E46/23-FUEL-Air_Intake_Ducts_Replacement/23-FUEL-Air_Intake_Ducts_Replacement.htm",
                INTAKE_MANIFOLD_ARTICLE,
            ),
        ),
    ),
)
