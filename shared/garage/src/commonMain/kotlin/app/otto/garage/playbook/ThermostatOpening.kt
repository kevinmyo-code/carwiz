package app.otto.garage.playbook

import app.otto.obd.MakerFamily
import kotlin.math.roundToInt

private const val ALLOWED_UNDER_CELSIUS = 11.0

internal data class ThermostatOpening(private val whose: String, val celsius: ClosedFloatingPointRange<Double>) {
    val stuckOpenBelowCelsius: Double get() = celsius.start - ALLOWED_UNDER_CELSIUS

    val said: String
        get() = "$whose thermostats start to open at " +
            if (celsius.start == celsius.endInclusive) inBothUnits(celsius.start) else "${inBothUnits(celsius)}, depending on the engine"

    companion object {
        fun of(make: String?): ThermostatOpening {
            val family = MakerFamily.of(make)
            return ThermostatOpening(if (family == null) "most" else "most ${make?.trim()}", openingCelsius(family))
        }
    }
}

private fun openingCelsius(family: MakerFamily?): ClosedFloatingPointRange<Double> = when (family) {
    MakerFamily.Honda, MakerFamily.Subaru -> 76.0..80.0
    MakerFamily.Nissan -> 76.0..82.0
    MakerFamily.Toyota -> 80.0..80.0
    MakerFamily.Jaguar -> 80.0..82.0
    MakerFamily.Mazda -> 80.0..84.0
    MakerFamily.Geo, MakerFamily.Kia, MakerFamily.Mitsubishi, MakerFamily.Suzuki -> 80.0..88.0
    MakerFamily.Chrysler, MakerFamily.Ford, null -> 80.0..90.0
    MakerFamily.Gm -> 82.0..91.0
    MakerFamily.Volkswagen -> 85.0..87.0
    MakerFamily.Mercedes -> 87.0..87.0
    MakerFamily.Bmw -> 89.0..95.0
}

internal fun inBothUnits(celsius: Double): String = "${celsius.roundToInt()} °C (${fahrenheit(celsius)} °F)"

private fun inBothUnits(celsius: ClosedFloatingPointRange<Double>): String =
    "${celsius.start.roundToInt()} to ${celsius.endInclusive.roundToInt()} °C " +
        "(${fahrenheit(celsius.start)} to ${fahrenheit(celsius.endInclusive)} °F)"

private fun fahrenheit(celsius: Double): Int = (celsius * 9 / 5 + 32).roundToInt()
