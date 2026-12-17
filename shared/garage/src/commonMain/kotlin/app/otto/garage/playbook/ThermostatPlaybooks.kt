package app.otto.garage.playbook

internal val THERMOSTAT_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0128"),
        causes = listOf(
            "a thermostat stuck open or opening early",
            "a coolant temperature sensor that reads low, or its wiring",
            "low coolant",
            "a cooling fan that runs all the time",
            "rarely, the engine computer's software",
        ),
        test = Thermostat,
        fix = "Check the coolant level with the engine cold. A healthy engine reaches 90 to 105 °C (194 to 221 °F) after about 10 " +
            "minutes of driving. If it stays colder, test the coolant temperature sensor first, since a sensor that reads low sets " +
            "the same code, then replace the thermostat. Cold weather and short trips can set it on a healthy car.",
        cost = CostRange(lowUsd = 150, highUsd = 750),
    ),
)
