package app.otto.obd

import app.otto.model.Units

enum class LiveUnit(private val scale: (Units) -> ShownUnit) {
    Percent(same("%", 1)),
    FuelTrim({ ShownUnit("%", 1, signed = true) { saeValue -> saeValue } }),
    Temperature({ ShownUnit(it.temperature.symbol, 0, fromSae = it.temperature::fromCelsius) }),
    Rpm(same("rpm", 0)),
    Speed({ ShownUnit(it.speed.symbol, 0, fromSae = it.speed::fromKilometresPerHour) }),
    Distance({ ShownUnit(it.distance.symbol, 0, fromSae = it.distance::fromKilometres) }),
    DegreesBeforeTopDeadCenter({ ShownUnit("° before top dead center", 1, short = "° BTDC") { saeValue -> saeValue } }),
    GramsPerSecond(same("g/s", 1)),
    Volts(same("V", 2)),
    Lambda(same("lambda", 3)),
    ;

    fun shownIn(units: Units): ShownUnit = scale(units)
}

class ShownUnit(val symbol: String, val decimals: Int, val signed: Boolean = false, val short: String = symbol, private val fromSae: (Double) -> Double) {
    fun of(saeValue: Double): Double = fromSae(saeValue)
}

private fun same(symbol: String, decimals: Int): (Units) -> ShownUnit = { ShownUnit(symbol, decimals) { saeValue -> saeValue } }
