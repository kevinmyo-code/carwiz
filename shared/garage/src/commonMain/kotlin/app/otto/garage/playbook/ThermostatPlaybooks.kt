package app.otto.garage.playbook

import app.otto.model.RepairKind

private val THERMOSTAT_JOB_COST = CostRange(lowUsd = 150, highUsd = 750)

internal val THERMOSTAT_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0128"),
        causes = listOf(
            Cause("a thermostat stuck open or opening early", RepairKind.Thermostat),
            Cause("a coolant temperature sensor that reads low, or its wiring", RepairKind.CoolantTempSensor, RepairKind.Wiring),
            Cause("low coolant", RepairKind.CoolingSystem),
            Cause("a cooling fan that runs all the time", RepairKind.CoolingSystem),
            Cause("rarely, the engine computer's software", RepairKind.Computer),
        ),
        test = Thermostat,
        fix = "Check the coolant level with the engine cold. After about 10 minutes of driving, a healthy engine holds steady at or " +
            "just above the temperature its thermostat opens at, which is 76 to 91 °C (169 to 195 °F) on most cars and higher on some " +
            "BMWs. If it stays colder than that, test the coolant temperature sensor first, since a sensor that reads low sets the " +
            "same code, then replace the thermostat. Cold weather and short trips can set it on a healthy car.",
        cost = THERMOSTAT_JOB_COST,
    ),
    CodePlaybook(
        codes = codes("P0125"),
        causes = listOf(
            Cause("a thermostat stuck open or opening early", RepairKind.Thermostat),
            Cause("a coolant temperature sensor that reads low, or its wiring or connector", RepairKind.CoolantTempSensor, RepairKind.Wiring),
            Cause("an intake air temperature sensor that reads wrong", RepairKind.IntakeAirTempSensor),
            Cause("low coolant", RepairKind.CoolingSystem),
            Cause("a cooling fan that runs all the time", RepairKind.CoolingSystem),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = Thermostat,
        fix = "Check the coolant level with the engine cold. The engine computer waits for warm coolant before it trusts the oxygen " +
            "sensors, and a healthy engine gets there within about 15 minutes of a cold start. If it stays colder, check the coolant " +
            "temperature sensor and its connector first, then replace the thermostat. Very cold weather can set it on a healthy car.",
        cost = THERMOSTAT_JOB_COST,
    ),
)
