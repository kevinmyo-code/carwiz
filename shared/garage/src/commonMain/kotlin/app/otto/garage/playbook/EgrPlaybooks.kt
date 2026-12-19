package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val NO_LIVE_TEST =
    "The app cannot open the EGR valve itself, so it has no live test for this code; a shop can command the valve open and watch the engine respond."

internal val EGR_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0400", "P0401"),
        causes = listOf(
            Cause("carbon clogging the EGR passages or tube", RepairKind.EgrValve),
            Cause("an EGR valve stuck closed or clogged with carbon", RepairKind.EgrValve),
            Cause("lost vacuum or signal to the valve: a cracked vacuum line, a failed control solenoid, or a wiring fault", RepairKind.EgrValve, RepairKind.Wiring),
            Cause("a failing sensor that measures the flow, such as the EGR position, pressure (DPFE) or temperature sensor, or the MAP sensor", RepairKind.EgrSensor, RepairKind.MapSensor),
        ),
        test = null,
        fix = "The valve itself is often not the problem. Check the vacuum line and the valve's connector, then have the valve and " +
            "its passages cleaned of carbon. Replace the valve or the flow sensor only once the passages are clear. $NO_LIVE_TEST",
        cost = CostRange(lowUsd = 100, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P0402"),
        causes = listOf(
            Cause("an EGR valve stuck open, often held off its seat by carbon", RepairKind.EgrValve),
            Cause("a control solenoid that sends the valve vacuum when it should not", RepairKind.EgrValve),
            Cause("a failing EGR position or pressure (DPFE) sensor", RepairKind.EgrSensor),
        ),
        test = null,
        fix = "A valve stuck open can make the engine idle rough or stall at stops. Check whether the valve closes, clean carbon off " +
            "the valve and its seat, and test the control solenoid and the flow sensor before replacing the valve. $NO_LIVE_TEST",
        cost = CostRange(lowUsd = 100, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P0403", "P0404"),
        causes = listOf(
            Cause("a failed EGR control solenoid or electric EGR valve", RepairKind.EgrValve),
            Cause("a broken wire or a loose or corroded connector in the valve's circuit", RepairKind.Wiring),
            Cause("an EGR valve sticking from carbon, so it does not follow the command", RepairKind.EgrValve),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Check the valve's connector and wiring, then test the solenoid or valve for power, ground and resistance. Clean or " +
            "replace a valve that sticks. $NO_LIVE_TEST",
        cost = CostRange(lowUsd = 100, highUsd = 600),
    ),
    CodePlaybook(
        codes = codes("P0405", "P0406", "P0407", "P0408", "P0409"),
        causes = listOf(
            Cause("a failing EGR position or pressure (DPFE) sensor", RepairKind.EgrSensor),
            Cause("a broken wire or a loose or corroded connector at the sensor", RepairKind.Wiring),
            Cause("an EGR valve with a built-in sensor that has failed", RepairKind.EgrValve),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Check the sensor's connector and wiring first, then test the sensor's reference voltage, ground and signal. Replace " +
            "the sensor, or the valve when the sensor is built into it.",
        cost = CostRange(lowUsd = 75, highUsd = 500),
    ),
)
