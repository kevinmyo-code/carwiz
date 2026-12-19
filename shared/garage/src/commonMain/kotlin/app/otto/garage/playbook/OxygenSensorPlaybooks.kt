package app.otto.garage.playbook

import app.otto.model.RepairKind

private val POSITIONS = listOf(1, 2).flatMap { bank -> (1..3).map { sensor -> bank to sensor } }

private enum class SensorCode(val offset: Int) { Circuit(0), Low(1), High(2), Slow(3), NoActivity(4), Heater(5) }

private fun code(bank: Int, sensor: Int, kind: SensorCode): String = "P0" + ((if (bank == 1) 130 else 150) + (sensor - 1) * 6 + kind.offset)

private fun oxygenSensor(sensor: Int): RepairKind = if (sensor == 1) RepairKind.FrontOxygenSensor else RepairKind.RearOxygenSensor

private const val WIRING_FIRST =
    "Look at the sensor's connector and wiring first, since exhaust heat often melts or chafes them, and check for exhaust leaks near the sensor."

private fun lowPlaybook(bank: Int, sensor: Int) = CodePlaybook(
    codes = codes(code(bank, sensor, SensorCode.Low)),
    causes = if (sensor == 1) {
        listOf(
            Cause("a failing oxygen sensor", oxygenSensor(sensor)),
            Cause("an exhaust leak ahead of the sensor, which lets in air that reads as lean", RepairKind.ExhaustLeak),
            Cause("a real lean mixture, such as a vacuum leak or weak fuel delivery", RepairKind.VacuumLeak, RepairKind.FuelPressure),
            Cause("a short to ground in the sensor's wiring", RepairKind.Wiring),
        )
    } else {
        listOf(
            Cause("a failing oxygen sensor", oxygenSensor(sensor)),
            Cause("an exhaust leak near the sensor", RepairKind.ExhaustLeak),
            Cause("a short to ground in the sensor's wiring", RepairKind.Wiring),
        )
    },
    test = OxygenSensorCheck(bank, sensor),
    fix = "$WIRING_FIRST Check the fuel trims for a real lean mixture. Replace the sensor only once the wiring, leaks and mixture are ruled out.",
    cost = CostRange(lowUsd = 100, highUsd = 520),
)

private fun highPlaybook(bank: Int, sensor: Int) = CodePlaybook(
    codes = codes(code(bank, sensor, SensorCode.High)),
    causes = listOf(
        Cause("a failing oxygen sensor, or one fouled by oil, coolant or silicone", oxygenSensor(sensor)),
        Cause("a short to voltage in the sensor's wiring", RepairKind.Wiring),
        Cause("a real rich mixture, such as a leaking injector or high fuel pressure", RepairKind.FuelInjector, RepairKind.FuelPressure),
    ),
    test = OxygenSensorCheck(bank, sensor),
    fix = "$WIRING_FIRST Check the fuel trims for a real rich mixture. A sensor fouled by coolant or oil points to a leak inside the engine that needs fixing too.",
    cost = CostRange(lowUsd = 100, highUsd = 520),
)

private fun responsePlaybook(bank: Int, sensor: Int) = CodePlaybook(
    codes = codes(code(bank, sensor, SensorCode.Circuit), code(bank, sensor, SensorCode.Slow), code(bank, sensor, SensorCode.NoActivity)),
    causes = listOf(
        Cause("an aged or contaminated oxygen sensor", oxygenSensor(sensor)),
        Cause("a broken wire or a loose or corroded connector", RepairKind.Wiring),
        Cause("a failed sensor heater, which keeps the sensor too cold to switch", oxygenSensor(sensor)),
        Cause("an exhaust leak near the sensor", RepairKind.ExhaustLeak),
    ),
    test = OxygenSensorCheck(bank, sensor),
    fix = "$WIRING_FIRST Check for a heater code too. If the wiring is sound, replace the sensor.",
    cost = CostRange(lowUsd = 100, highUsd = 520),
)

internal val OXYGEN_SENSOR_PLAYBOOKS = POSITIONS.flatMap { (bank, sensor) -> listOf(lowPlaybook(bank, sensor), highPlaybook(bank, sensor), responsePlaybook(bank, sensor)) } +
    CodePlaybook(
        codes = codes(*POSITIONS.map { (bank, sensor) -> code(bank, sensor, SensorCode.Heater) }.toTypedArray()),
        causes = listOf(
            Cause("a failed heater element inside the oxygen sensor", RepairKind.FrontOxygenSensor, RepairKind.RearOxygenSensor),
            Cause("a blown fuse or a failed relay in the heater circuit", RepairKind.Wiring),
            Cause("damaged wiring or a corroded connector at the sensor", RepairKind.Wiring),
            Cause("rarely, the engine computer", RepairKind.Computer),
        ),
        test = null,
        fix = "Check the fuse for the oxygen sensor heaters, then the connector and wiring. A shop can measure the heater's resistance " +
            "against the maker's figure. If the heater is open, replace the sensor, since the heater is built into it.",
        cost = CostRange(lowUsd = 100, highUsd = 520),
    )
