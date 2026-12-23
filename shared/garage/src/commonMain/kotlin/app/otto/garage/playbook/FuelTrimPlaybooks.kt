package app.otto.garage.playbook

import app.otto.model.RepairKind

internal val FUEL_TRIM_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0171", "P0174"),
        causes = listOf(
            Cause("a vacuum leak: a cracked intake or PCV hose, a stuck PCV valve, or a leaking intake gasket", RepairKind.VacuumLeak),
            Cause("a dirty or failing mass airflow (MAF) sensor that reads low, on cars that have one", RepairKind.MafSensor),
            Cause("weak fuel delivery: a clogged fuel filter, a weak fuel pump, or a failing pressure regulator", RepairKind.FuelPressure),
            Cause("clogged fuel injectors", RepairKind.FuelInjector),
            Cause("an exhaust leak ahead of the front oxygen sensor", RepairKind.ExhaustLeak),
        ),
        test = FuelTrims,
        fix = "Look for the vacuum leak first: listen for a hiss at idle, check the intake and PCV hoses, or ask a shop for a smoke test. " +
            "If there is no leak, clean the MAF sensor with MAF cleaner if the car has one, then have the fuel pressure tested.",
        cost = CostRange(lowUsd = 20, highUsd = 900),
    ),
    CodePlaybook(
        codes = codes("P0172", "P0175"),
        causes = listOf(
            Cause("a leaking fuel injector", RepairKind.FuelInjector),
            Cause("an EVAP purge valve stuck open", RepairKind.PurgeValve),
            Cause("fuel pressure too high from a failing pressure regulator", RepairKind.FuelPressure),
            Cause("a mass airflow (MAF) sensor that reads high, on cars that have one", RepairKind.MafSensor),
            Cause("a coolant temperature sensor that reads cold", RepairKind.CoolantTempSensor),
        ),
        test = FuelTrims,
        fix = "Check the EVAP purge valve first, since it is cheap, then have the fuel pressure tested, then the injectors. " +
            "Do not let it run rich for long: the extra fuel can overheat and ruin the catalytic converter.",
        cost = CostRange(lowUsd = 50, highUsd = 900),
    ),
    CodePlaybook(
        codes = codes("P0170", "P0173"),
        causes = listOf(
            Cause("a vacuum leak: a cracked intake boot, crankcase vent hose, or intake gasket", RepairKind.VacuumLeak),
            Cause("a dirty or failing mass airflow (MAF) sensor, on cars that have one", RepairKind.MafSensor),
            Cause("fuel pressure that is too low or too high", RepairKind.FuelPressure),
            Cause("a worn front oxygen sensor", RepairKind.FrontOxygenSensor),
            Cause("a clogged or leaking fuel injector", RepairKind.FuelInjector),
        ),
        test = FuelTrims,
        fix = "The fuel correction on one bank of cylinders went out of range. The code does not say if the engine runs lean or rich, " +
            "so run the fuel trim test first. If it runs lean, look for a vacuum leak: flex the rubber intake boot, since cracks " +
            "hide in its folds, and check the crankcase vent hoses. If it runs rich, check the fuel pressure and the injectors.",
        cost = CostRange(lowUsd = 20, highUsd = 900),
    ),
)
