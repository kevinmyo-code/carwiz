package app.otto.garage.playbook

import app.otto.model.RepairKind

internal val CHRYSLER_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P1281"),
        causes = listOf(
            Cause("a thermostat stuck open", RepairKind.Thermostat),
            Cause("a coolant temperature sensor that reads low, or high resistance in its wiring", RepairKind.CoolantTempSensor, RepairKind.Wiring),
            Cause("low coolant or the wrong coolant mix", RepairKind.CoolingSystem),
        ),
        test = Thermostat,
        fix = "The engine computer sets this when the coolant stays below about 80 °C (176 °F) on a drive. How long it waits depends " +
            "on the load and on how cold the engine started, and very cold weather alone can set it. Check the coolant level with " +
            "the engine cold. If the engine stays cold on a drive, test the coolant temperature sensor and its wiring first, since a " +
            "sensor that reads low sets the same code, then replace the thermostat.",
        cost = CostRange(lowUsd = 80, highUsd = 310),
    ),
    CodePlaybook(
        codes = codes("P1282"),
        causes = listOf(
            Cause("an open or short to ground in the wire from the engine computer to the fuel pump relay", RepairKind.Wiring),
            Cause("an open in the relay's power feed, such as a blown fuse", RepairKind.Wiring),
            Cause("a failed fuel pump relay", RepairKind.FuelPumpRelay),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "With the relay pulled and the key on, check for 12 volts at the relay socket. If it is missing, trace the fused " +
            "feed. If it is there, check the control wire from the engine computer to the relay for an open or a short to " +
            "ground. Swap in a known good relay of the same type to rule the relay out.",
        cost = CostRange(lowUsd = 20, highUsd = 250),
    ),
)
