package app.otto.garage.playbook

import app.otto.model.RepairKind

internal val CATALYST_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0420", "P0430"),
        causes = listOf(
            Cause("a worn catalytic converter", RepairKind.Catalyst),
            Cause("a faulty rear (downstream) oxygen sensor", RepairKind.RearOxygenSensor),
            Cause("an exhaust leak near the oxygen sensors", RepairKind.ExhaustLeak),
            Cause("an engine fault that hurts the converter, such as a misfire, burning oil, or running rich", RepairKind.Other),
        ),
        test = Catalyst,
        fix = "Fix any misfire or fuel trim fault first, or a new converter fails too. Check for exhaust leaks and test the rear " +
            "oxygen sensor before buying a converter. In the US, the maker's emissions warranty covers the converter for 8 years or " +
            "80,000 miles, whichever comes first, so ask a dealer before paying. Buy one that is legal where the user lives: " +
            "California and some other states require a CARB-approved converter.",
        cost = CostRange(lowUsd = 100, highUsd = 2_500),
    ),
)
