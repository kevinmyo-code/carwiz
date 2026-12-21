package app.otto.garage.playbook

private const val STAYS_COLD_BELOW_CELSIUS = 71.0
private const val NORMAL_FROM_CELSIUS = 85.0
private const val STILL_WARMING_RISE_CELSIUS = 3.0

enum class ThermostatFinding(override val said: String) : Finding {
    Normal(
        "the coolant reaches normal temperature on a steady drive, 85 °C (185 °F) or more, so the thermostat closes now. Cold " +
            "weather and short trips can still set the code; check the coolant level.",
    ),
    StillWarming(
        "the coolant was still rising during the steady drive, so the engine had not finished warming up. Keep driving a few " +
            "more minutes at a steady speed, then ask again.",
    ),
    StaysCold(
        "the coolant stays below 71 °C (160 °F) on a steady drive after warming up: a thermostat stuck open is most likely, or a " +
            "coolant temperature sensor that reads low. Check the coolant level, and have the sensor checked before buying a thermostat.",
    ),
    Borderline(
        "the coolant warms up but stays below 85 °C (185 °F) on a steady drive. That can be normal on a car whose thermostat opens " +
            "near 76 °C (169 °F), as on many Hondas; on most others the thermostat may open early. Compare with the opening " +
            "temperature of this car's thermostat, and retest after a 15-minute drive, ideally on a cold day.",
    ),
}

internal data class CoolantRead(val start: Double, val end: Double)

private class ThermostatRow(val finding: ThermostatFinding, val matches: (CoolantRead) -> Boolean)

private val THERMOSTAT_TABLE = listOf(
    ThermostatRow(ThermostatFinding.Normal) { it.end >= NORMAL_FROM_CELSIUS },
    ThermostatRow(ThermostatFinding.StillWarming) { it.end - it.start >= STILL_WARMING_RISE_CELSIUS },
    ThermostatRow(ThermostatFinding.StaysCold) { it.end < STAYS_COLD_BELOW_CELSIUS },
    ThermostatRow(ThermostatFinding.Borderline) { true },
)

internal fun thermostatFinding(read: CoolantRead): ThermostatFinding = THERMOSTAT_TABLE.first { it.matches(read) }.finding
