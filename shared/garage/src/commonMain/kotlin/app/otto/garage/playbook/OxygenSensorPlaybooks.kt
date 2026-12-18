package app.otto.garage.playbook

private val POSITIONS = listOf(1, 2).flatMap { bank -> (1..3).map { sensor -> bank to sensor } }

private enum class SensorCode(val offset: Int) { Circuit(0), Low(1), High(2), Slow(3), NoActivity(4), Heater(5) }

private fun code(bank: Int, sensor: Int, kind: SensorCode): String = "P0" + ((if (bank == 1) 130 else 150) + (sensor - 1) * 6 + kind.offset)

private const val WIRING_FIRST =
    "Look at the sensor's connector and wiring first, since exhaust heat often melts or chafes them, and check for exhaust leaks near the sensor."

private fun lowPlaybook(bank: Int, sensor: Int) = CodePlaybook(
    codes = codes(code(bank, sensor, SensorCode.Low)),
    causes = if (sensor == 1) {
        listOf(
            "a failing oxygen sensor",
            "an exhaust leak ahead of the sensor, which lets in air that reads as lean",
            "a real lean mixture, such as a vacuum leak or weak fuel delivery",
            "a short to ground in the sensor's wiring",
        )
    } else {
        listOf(
            "a failing oxygen sensor",
            "an exhaust leak near the sensor",
            "a short to ground in the sensor's wiring",
        )
    },
    test = OxygenSensorCheck(bank, sensor),
    fix = "$WIRING_FIRST Check the fuel trims for a real lean mixture. Replace the sensor only once the wiring, leaks and mixture are ruled out.",
    cost = CostRange(lowUsd = 100, highUsd = 520),
)

private fun highPlaybook(bank: Int, sensor: Int) = CodePlaybook(
    codes = codes(code(bank, sensor, SensorCode.High)),
    causes = listOf(
        "a failing oxygen sensor, or one fouled by oil, coolant or silicone",
        "a short to voltage in the sensor's wiring",
        "a real rich mixture, such as a leaking injector or high fuel pressure",
    ),
    test = OxygenSensorCheck(bank, sensor),
    fix = "$WIRING_FIRST Check the fuel trims for a real rich mixture. A sensor fouled by coolant or oil points to a leak inside the engine that needs fixing too.",
    cost = CostRange(lowUsd = 100, highUsd = 520),
)

private fun responsePlaybook(bank: Int, sensor: Int) = CodePlaybook(
    codes = codes(code(bank, sensor, SensorCode.Circuit), code(bank, sensor, SensorCode.Slow), code(bank, sensor, SensorCode.NoActivity)),
    causes = listOf(
        "an aged or contaminated oxygen sensor",
        "a broken wire or a loose or corroded connector",
        "a failed sensor heater, which keeps the sensor too cold to switch",
        "an exhaust leak near the sensor",
    ),
    test = OxygenSensorCheck(bank, sensor),
    fix = "$WIRING_FIRST Check for a heater code too. If the wiring is sound, replace the sensor.",
    cost = CostRange(lowUsd = 100, highUsd = 520),
)

internal val OXYGEN_SENSOR_PLAYBOOKS = POSITIONS.flatMap { (bank, sensor) -> listOf(lowPlaybook(bank, sensor), highPlaybook(bank, sensor), responsePlaybook(bank, sensor)) } +
    CodePlaybook(
        codes = codes(*POSITIONS.map { (bank, sensor) -> code(bank, sensor, SensorCode.Heater) }.toTypedArray()),
        causes = listOf(
            "a failed heater element inside the oxygen sensor",
            "a blown fuse or a failed relay in the heater circuit",
            "damaged wiring or a corroded connector at the sensor",
            "rarely, the engine computer",
        ),
        test = null,
        fix = "Check the fuse for the oxygen sensor heaters, then the connector and wiring. A shop can measure the heater's resistance " +
            "against the maker's figure. If the heater is open, replace the sensor, since the heater is built into it.",
        cost = CostRange(lowUsd = 100, highUsd = 520),
    )
