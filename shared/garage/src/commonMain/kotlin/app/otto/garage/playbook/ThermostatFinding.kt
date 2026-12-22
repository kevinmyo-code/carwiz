package app.otto.garage.playbook

private const val STILL_WARMING_RISE_CELSIUS = 3.0

enum class ThermostatVerdict { Normal, StillWarming, StaysCold, Borderline }

data class ThermostatFinding internal constructor(val verdict: ThermostatVerdict, private val opening: ThermostatOpening) : Finding {
    override val said: String
        get() = when (verdict) {
            ThermostatVerdict.Normal ->
                "the coolant reaches ${inBothUnits(opening.celsius.endInclusive)} or more on a steady drive, and ${opening.said}, so the " +
                    "thermostat closes now. Cold weather and short trips can still set the code; check the coolant level."
            ThermostatVerdict.StillWarming ->
                "the coolant was still rising during the steady drive, so the engine had not finished warming up. Keep driving a few " +
                    "more minutes at a steady speed, then ask again."
            ThermostatVerdict.StaysCold ->
                "the coolant stays below ${inBothUnits(opening.stuckOpenBelowCelsius)} on a steady drive after warming up, and " +
                    "${opening.said}: a thermostat stuck open is most likely, or a coolant temperature sensor that reads low. Check the " +
                    "coolant level, and have the sensor checked before buying a thermostat."
            ThermostatVerdict.Borderline ->
                "the coolant warms up on a steady drive but stays below ${inBothUnits(opening.celsius.endInclusive)}, and ${opening.said}. " +
                    "Look up the opening temperature of this car's own thermostat. If the coolant reaches it, the thermostat closes now. " +
                    "If the coolant stays more than 11 °C (20 °F) under it, a thermostat stuck open is most likely, or a sensor that " +
                    "reads low. In between, check the coolant level and retest after a 15-minute drive, ideally on a cold day."
        }
}

internal data class CoolantRead(val start: Double, val end: Double)

private class ThermostatRow(val verdict: ThermostatVerdict, val matches: (CoolantRead, ThermostatOpening) -> Boolean)

private val THERMOSTAT_TABLE = listOf(
    ThermostatRow(ThermostatVerdict.Normal) { read, opening -> read.end >= opening.celsius.endInclusive },
    ThermostatRow(ThermostatVerdict.StillWarming) { read, _ -> read.end - read.start >= STILL_WARMING_RISE_CELSIUS },
    ThermostatRow(ThermostatVerdict.StaysCold) { read, opening -> read.end < opening.stuckOpenBelowCelsius },
    ThermostatRow(ThermostatVerdict.Borderline) { _, _ -> true },
)

internal fun thermostatFinding(read: CoolantRead, opening: ThermostatOpening): ThermostatFinding =
    ThermostatFinding(THERMOSTAT_TABLE.first { it.matches(read, opening) }.verdict, opening)
