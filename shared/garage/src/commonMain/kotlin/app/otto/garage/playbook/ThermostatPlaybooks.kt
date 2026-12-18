package app.otto.garage.playbook

private val THERMOSTAT_JOB_COST = CostRange(lowUsd = 150, highUsd = 750)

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
        cost = THERMOSTAT_JOB_COST,
    ),
    CodePlaybook(
        codes = codes("P0125"),
        causes = listOf(
            "a thermostat stuck open or opening early",
            "a coolant temperature sensor that reads low, or its wiring or connector",
            "an intake air temperature sensor that reads wrong",
            "low coolant",
            "a cooling fan that runs all the time",
            "rarely, the engine computer",
        ),
        test = Thermostat,
        fix = "Check the coolant level with the engine cold. The engine computer waits for warm coolant before it trusts the oxygen " +
            "sensors, and a healthy engine gets there within about 15 minutes of a cold start. If it stays colder, check the coolant " +
            "temperature sensor and its connector first, then replace the thermostat. Very cold weather can set it on a healthy car.",
        cost = THERMOSTAT_JOB_COST,
    ),
)
