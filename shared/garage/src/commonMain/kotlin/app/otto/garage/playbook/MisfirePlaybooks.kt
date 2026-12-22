package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val FLASHING_LIGHT =
    "If the check engine light flashes while driving, ease off the gas: the misfire is heavy enough to overheat the catalytic " +
        "converter, which ruins it and can start a fire. If it keeps flashing, pull over when it is safe, away from dry grass, and " +
        "turn the engine off for 10 minutes. If it flashes again after that, have the car towed, or drive slowly and only as far " +
        "as the nearest shop."

internal val MISFIRE_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0300"),
        causes = listOf(
            Cause("worn spark plugs, or failing ignition coils or plug wires", RepairKind.SparkPlugs, RepairKind.IgnitionCoil),
            Cause("a vacuum or intake leak that leans the mixture", RepairKind.VacuumLeak),
            Cause("low fuel pressure, or dirty or failing fuel injectors", RepairKind.FuelPressure, RepairKind.FuelInjector),
            Cause("a faulty sensor, such as the mass airflow (MAF), crankshaft or camshaft sensor", RepairKind.MafSensor, RepairKind.CrankSensor, RepairKind.CamSensor),
            Cause("a mechanical fault: low compression, a leaking head gasket, worn valves, or a stuck EGR valve", RepairKind.EngineMechanical, RepairKind.EgrValve),
        ),
        test = Misfire,
        fix = "Find which cylinders misfire, from the app's test or a scan tool, and check the fuel trims: lean trims point to a " +
            "vacuum leak or fuel delivery. Then inspect the spark plugs and coils, test the fuel pressure, smoke test for leaks, and " +
            "do a compression test last. $FLASHING_LIGHT",
        cost = CostRange(lowUsd = 100, highUsd = 2_000),
    ),
    CodePlaybook(
        codes = codes("P0301", "P0302", "P0303", "P0304", "P0305", "P0306", "P0307", "P0308", "P0309", "P0310", "P0311", "P0312"),
        causes = listOf(
            Cause("a worn or fouled spark plug, or a cracked plug wire, on that cylinder", RepairKind.SparkPlugs),
            Cause("a failing ignition coil on that cylinder", RepairKind.IgnitionCoil),
            Cause("a clogged or failing fuel injector on that cylinder", RepairKind.FuelInjector),
            Cause("low compression on that cylinder, from a valve, the piston rings, or the head gasket", RepairKind.EngineMechanical),
            Cause("a vacuum leak near that cylinder's intake runner", RepairKind.VacuumLeak),
        ),
        test = Misfire,
        fix = "Swap that cylinder's ignition coil with a neighbour's, clear the codes, and drive. If the misfire moves to the other " +
            "cylinder, replace the coil. If it stays, check or swap the spark plug, then test the injector, then have a compression " +
            "test done. $FLASHING_LIGHT",
        cost = CostRange(lowUsd = 100, highUsd = 2_000),
    ),
)
