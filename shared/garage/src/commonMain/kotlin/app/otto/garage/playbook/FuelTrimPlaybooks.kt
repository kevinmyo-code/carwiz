package app.otto.garage.playbook

internal val FUEL_TRIM_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0171", "P0174"),
        causes = listOf(
            "a vacuum leak: a cracked intake or PCV hose, a stuck PCV valve, or a leaking intake gasket",
            "a dirty or failing mass airflow (MAF) sensor that reads low",
            "weak fuel delivery: a clogged fuel filter, a weak fuel pump, or a failing pressure regulator",
            "clogged fuel injectors",
            "an exhaust leak ahead of the front oxygen sensor",
        ),
        test = FuelTrims,
        fix = "Look for the vacuum leak first: listen for a hiss at idle, check the intake and PCV hoses, or ask a shop for a smoke test. " +
            "If there is no leak, clean the MAF sensor with MAF cleaner, then have the fuel pressure tested.",
        cost = CostRange(lowUsd = 20, highUsd = 900),
    ),
    CodePlaybook(
        codes = codes("P0172", "P0175"),
        causes = listOf(
            "a leaking fuel injector",
            "an EVAP purge valve stuck open",
            "fuel pressure too high from a failing pressure regulator",
            "a mass airflow (MAF) sensor that reads high",
            "a coolant temperature sensor that reads cold",
        ),
        test = FuelTrims,
        fix = "Check the EVAP purge valve first, since it is cheap, then have the fuel pressure tested, then the injectors. " +
            "Do not let it run rich for long: the extra fuel can overheat and ruin the catalytic converter.",
        cost = CostRange(lowUsd = 50, highUsd = 900),
    ),
)
