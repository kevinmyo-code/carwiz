package app.otto.garage.playbook

import app.otto.model.RepairKind
import app.otto.obd.DtcCode

private const val CIRCUIT_FIX =
    "Look at the sensor's connector first: unplugged, loose, corroded or with bent pins. Then follow its wiring for chafing or melting. " +
        "A shop checks the supply voltage and ground at the connector. Replace the sensor only once the wiring checks out."

private fun circuitPlaybook(codes: Set<DtcCode>, sensor: Sensor?, part: String, kind: RepairKind, cost: CostRange) = CodePlaybook(
    codes = codes,
    causes = listOf(
        Cause("a damaged wire, or a loose or corroded connector, at the $part", RepairKind.Wiring),
        Cause("a failed $part", kind),
        Cause("rarely, the engine computer", RepairKind.Computer),
    ),
    test = sensor?.let(::SensorReadingCheck),
    fix = CIRCUIT_FIX,
    cost = cost,
)

private val MASS_AIR_FLOW_COST = CostRange(lowUsd = 100, highUsd = 470)
private val MAP_SENSOR_COST = CostRange(lowUsd = 100, highUsd = 300)
private val INTAKE_AIR_SENSOR_COST = CostRange(lowUsd = 85, highUsd = 380)
private val COOLANT_SENSOR_COST = CostRange(lowUsd = 100, highUsd = 585)
private val THROTTLE_SENSOR_COST = CostRange(lowUsd = 150, highUsd = 770)

internal val ENGINE_SENSOR_PLAYBOOKS = listOf(
    circuitPlaybook(codes("P0100", "P0102", "P0103", "P0104"), Sensor.MassAirFlow, "mass air flow sensor", RepairKind.MafSensor, MASS_AIR_FLOW_COST),
    CodePlaybook(
        codes = codes("P0101"),
        causes = listOf(
            Cause("a dirty or contaminated mass air flow sensor, which reads less air than the engine draws", RepairKind.MafSensor),
            Cause("an air leak after the sensor, such as a split intake hose, a loose clamp, a PCV hose or a vacuum leak", RepairKind.VacuumLeak),
            Cause("a clogged air filter", RepairKind.AirIntake),
            Cause("a failed sensor, or its wiring", RepairKind.MafSensor, RepairKind.Wiring),
            Cause("rarely, the engine computer's software", RepairKind.Computer),
        ),
        test = SensorReadingCheck(Sensor.MassAirFlow),
        fix = "Check the air filter and the intake hose between the sensor and the engine for splits and loose clamps. Clean the " +
            "sensor with mass air flow sensor cleaner only, without touching the element. If the code returns, a shop compares the " +
            "sensor's reading with the maker's figure and checks for vacuum leaks before replacing it.",
        cost = CostRange(lowUsd = 55, highUsd = 470),
    ),
    circuitPlaybook(codes("P0105", "P0107", "P0108", "P0109"), null, "manifold absolute pressure sensor", RepairKind.MapSensor, MAP_SENSOR_COST),
    CodePlaybook(
        codes = codes("P0106"),
        causes = listOf(
            Cause("a vacuum leak, or a split or clogged hose or port feeding the manifold absolute pressure sensor", RepairKind.VacuumLeak, RepairKind.MapSensor),
            Cause("a failed sensor, or its wiring", RepairKind.MapSensor, RepairKind.Wiring),
            Cause("an engine mechanical problem that lowers intake vacuum", RepairKind.EngineMechanical),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Check the sensor's vacuum hose or seal for splits and blockage, and listen for vacuum leaks. A shop watches the sensor " +
            "with a scan tool and a hand vacuum pump before replacing it. The app cannot read this sensor live yet.",
        cost = CostRange(lowUsd = 100, highUsd = 1_000),
    ),
    circuitPlaybook(codes("P0110", "P0112", "P0113", "P0114"), Sensor.IntakeAirTemperature, "intake air temperature sensor", RepairKind.IntakeAirTempSensor, INTAKE_AIR_SENSOR_COST),
    CodePlaybook(
        codes = codes("P0111"),
        causes = listOf(
            Cause("a failed intake air temperature sensor that reads wrong but in range", RepairKind.IntakeAirTempSensor),
            Cause("a faulty or corroded connector or wiring", RepairKind.Wiring),
            Cause("a failed mass air flow sensor, on cars where the two share a housing", RepairKind.MafSensor),
            Cause("a dirty air filter", RepairKind.AirIntake),
        ),
        test = SensorReadingCheck(Sensor.IntakeAirTemperature),
        fix = "After the car sits overnight, compare the intake air and coolant readings before starting: they should be close. Check " +
            "the connector and wiring, then replace the sensor if its reading stays off.",
        cost = INTAKE_AIR_SENSOR_COST,
    ),
    circuitPlaybook(codes("P0115", "P0117", "P0118", "P0119"), Sensor.CoolantTemperature, "coolant temperature sensor", RepairKind.CoolantTempSensor, COOLANT_SENSOR_COST),
    CodePlaybook(
        codes = codes("P0116"),
        causes = listOf(
            Cause("a failed coolant temperature sensor that reads wrong but in range", RepairKind.CoolantTempSensor),
            Cause("rusty, dirty or low coolant", RepairKind.CoolingSystem),
            Cause("a faulty or corroded connector or wiring", RepairKind.Wiring),
            Cause("a thermostat that opens at the wrong temperature", RepairKind.Thermostat),
        ),
        test = SensorReadingCheck(Sensor.CoolantTemperature),
        fix = "With the engine cold, check the coolant level and condition. After the car sits overnight, compare the coolant and intake " +
            "air readings before starting: they should be close. Check the connector and wiring, then replace the sensor if its reading stays off.",
        cost = COOLANT_SENSOR_COST,
    ),
    circuitPlaybook(codes("P0120", "P0122", "P0123", "P0124"), Sensor.Throttle, "throttle position sensor", RepairKind.ThrottlePositionSensor, THROTTLE_SENSOR_COST),
    CodePlaybook(
        codes = codes("P0121"),
        causes = listOf(
            Cause("a worn or failed throttle position sensor", RepairKind.ThrottlePositionSensor),
            Cause("a dirty or carbon-filled throttle body", RepairKind.ThrottleBody),
            Cause("a faulty or corroded connector or wiring", RepairKind.Wiring),
            Cause("a floor mat pressing or jamming the pedal", RepairKind.Other),
        ),
        test = SensorReadingCheck(Sensor.Throttle),
        fix = "Check that the floor mat clears the pedal and look at the connector. A shop watches the sensor for flat spots while the " +
            "throttle moves. On most newer cars the sensor is part of the throttle body, so the fix is often a throttle body.",
        cost = THROTTLE_SENSOR_COST,
    ),
)
