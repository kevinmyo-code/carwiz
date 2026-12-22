package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.EngineDrawing
import app.otto.model.EngineLayout
import app.otto.model.EnginePlan
import app.otto.model.LeakSpot
import app.otto.model.LeakZone
import app.otto.model.RepairKind

data class VacuumLeakMap(
    val engine: String,
    val cars: List<CarMatch>,
    val drawing: EngineDrawing,
    val spots: List<LeakSpot>,
    val source: OwnerReports,
) {
    constructor(family: EngineFamily, spots: List<LeakSpot>, source: OwnerReports) :
        this(family.name, family.cars, EngineDrawing(family.engine.plan, ofThisCar = true), spots, source)

    constructor(engine: String, cars: List<CarMatch>, layout: EngineLayout, turbo: Boolean, spots: List<LeakSpot>, source: OwnerReports) :
        this(engine, cars, EngineDrawing(EnginePlan.typical(layout, turbo), ofThisCar = false), spots, source)

    init {
        require(spots.size >= MIN_SPOTS) { "$engine names at least $MIN_SPOTS spots to check" }
        require(drawing.plan.turbo || spots.none { it.zone in TURBO_ONLY }) { "$engine has no turbo, so it has no charge pipe or intercooler" }
    }

    private companion object {
        const val MIN_SPOTS = 3
        val TURBO_ONLY = setOf(LeakZone.ChargePipe, LeakZone.Intercooler)
    }
}

object VacuumLeakMaps {
    val engines: List<VacuumLeakMap> = BMW_LEAK_MAPS + BMW_CLASSIC_LEAK_MAPS + JEEP_LEAK_MAPS + FORD_LEAK_MAPS + HONDA_LEAK_MAPS +
        MAZDA_LEAK_MAPS + MITSUBISHI_LEAK_MAPS + NISSAN_LEAK_MAPS

    val anyEngine = VacuumLeakMap(
        engine = "Any engine",
        cars = emptyList(),
        layout = EngineLayout.Inline4,
        turbo = false,
        spots = listOf(
            LeakSpot(
                "Intake manifold gasket",
                LeakZone.IntakeManifoldGasket,
                "At idle, spray short bursts of carb cleaner along the gasket edge. An idle change marks the leak.",
            ),
            LeakSpot(
                "PCV valve and its hose",
                LeakZone.CrankcaseVent,
                "Look for a cracked or collapsed hose. Wiggle it at idle and listen for a hiss or an idle change.",
            ),
            LeakSpot(
                "Brake booster hose",
                LeakZone.BrakeBoosterHose,
                "Look for cracks and a loose fit at both ends. Listen for a hiss that changes when you press the brake.",
            ),
            LeakSpot(
                "Cracked intake tube between the air filter box and the throttle body",
                LeakZone.AirIntakeBoot,
                "Squeeze and bend the tube and look for cracks, mainly on the underside.",
            ),
            LeakSpot("EVAP purge valve stuck open", LeakZone.EvapPurgeLine, "Pinch the purge hose at idle. If the short-term fuel trim falls back toward zero, the valve leaks."),
        ),
        source = OwnerReports(
            listOf(
                "https://carcodefinder.com/guides/how-to-check-for-vacuum-leak/",
                "https://jeepfixes.com/how-to-diagnose-a-jeep-vacuum-leak/",
            ),
        ),
    )

    fun of(car: CarDetails): VacuumLeakMap = engines.firstOrNull { map -> map.cars.any { it.fits(car) } } ?: anyEngine
}

val CodePlaybook.namesVacuumLeak: Boolean get() = causes.any { RepairKind.VacuumLeak in it.kinds }
