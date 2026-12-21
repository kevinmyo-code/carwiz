package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.EngineMount
import app.otto.model.LeakSpot
import app.otto.model.LeakZone
import app.otto.model.RepairKind

data class VacuumLeakMap(
    val family: EngineFamily?,
    val spots: List<LeakSpot>,
    val source: OwnerReports,
) {
    init {
        val engine = family?.name ?: "the list for any engine"
        val plan = family?.engine?.plan
        val turbo = plan?.turbo == true
        require(spots.size >= MIN_SPOTS) { "$engine names at least $MIN_SPOTS spots to check" }
        require(turbo || spots.none { it.zone in TURBO_ONLY }) { "$engine has no turbo, so it has no charge pipe or intercooler" }
        require(!turbo || plan.mount == EngineMount.Lengthwise || plan.layout.banks > 1) { "$engine is a crosswise inline turbo, which the leak drawing does not cover" }
    }

    private companion object {
        const val MIN_SPOTS = 3
        val TURBO_ONLY = setOf(LeakZone.ChargePipe, LeakZone.Intercooler)
    }
}

object VacuumLeakMaps {
    val engines: List<VacuumLeakMap> = BMW_LEAK_MAPS + JEEP_LEAK_MAPS + FORD_LEAK_MAPS + HONDA_LEAK_MAPS

    val anyEngine = VacuumLeakMap(
        family = null,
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

    fun of(car: CarDetails): VacuumLeakMap = EngineFamilies.of(car)?.let { family -> engines.firstOrNull { it.family == family } } ?: anyEngine
}

val CodePlaybook.namesVacuumLeak: Boolean get() = causes.any { RepairKind.VacuumLeak in it.kinds }
