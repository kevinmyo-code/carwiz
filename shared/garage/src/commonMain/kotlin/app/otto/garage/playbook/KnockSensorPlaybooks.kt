package app.otto.garage.playbook

import app.otto.model.RepairKind

private const val NO_LIVE_TEST =
    "Generic OBD gives no live value for the knock sensor's signal or for how much timing the engine computer pulls back, " +
        "so the app has no live test for this code."

private const val UNDER_THE_MANIFOLD =
    "On some V6 and V8 engines the sensor sits under the intake manifold, which adds hours of labor."

private val KNOCK_SENSOR_COST = CostRange(lowUsd = 50, highUsd = 600)

internal val KNOCK_SENSOR_PLAYBOOKS = listOf(
    CodePlaybook(
        codes = codes("P0325", "P0327", "P0328", "P0329", "P0330", "P0332", "P0333", "P0334"),
        causes = listOf(
            Cause("a failed knock sensor", RepairKind.KnockSensor),
            Cause("a damaged wire, or a loose, corroded or wet connector, at the sensor", RepairKind.Wiring),
            Cause("a sensor bolt that is loose or overtightened", RepairKind.KnockSensor),
            Cause("less often, an engine that runs lean or hot, or an EGR fault", RepairKind.Other),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "This code reports a fault in the sensor's circuit, not a knock the sensor heard. The engine computer may pull " +
            "back the timing while it is set, so the car can feel down on power and use more fuel, but it can usually be driven " +
            "to a shop. Look at the connector and wiring first. A shop tests the sensor's resistance and signal against the " +
            "maker's figure before replacing it, and tightens a new sensor to the maker's torque. $UNDER_THE_MANIFOLD $NO_LIVE_TEST",
        cost = KNOCK_SENSOR_COST,
    ),
    CodePlaybook(
        codes = codes("P0326", "P0331"),
        causes = listOf(
            Cause("a failed knock sensor", RepairKind.KnockSensor),
            Cause("a damaged wire, or a loose, corroded or wet connector, at the sensor", RepairKind.Wiring),
            Cause("real knock, from fuel with a lower octane than the maker calls for, carbon in the cylinders, or an engine that runs lean or hot", RepairKind.Other),
            Cause("a knock from inside the engine, such as worn bearings", RepairKind.EngineMechanical),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Listen for a ping or a knock when the car speeds up. If the engine knocks, fill up with the octane the owner's " +
            "manual names and drive gently until a shop checks it, since a deep knock can mean worn bearings. If it does not " +
            "knock, check the connector and wiring, then the sensor's signal. Do not replace the sensor on the code alone. " +
            "$UNDER_THE_MANIFOLD $NO_LIVE_TEST",
        cost = KNOCK_SENSOR_COST,
    ),
)
