package app.otto.garage

import app.otto.model.Units
import kotlin.math.roundToInt

fun alertTrim(percent: Double): String {
    val whole = percent.roundToInt()
    return "${if (whole > 0) "+" else ""}$whole %"
}

fun alertTemperature(celsius: Double, units: Units): String = "${units.temperature.fromCelsius(celsius).roundToInt()} ${units.temperature.symbol}"
