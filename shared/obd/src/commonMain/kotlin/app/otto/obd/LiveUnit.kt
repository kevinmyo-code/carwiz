package app.otto.obd

import app.otto.model.Units

enum class LiveUnit(private val scale: (Units) -> ShownUnit) {
    Percent(same("%", 1)),
    Temperature({ ShownUnit(it.temperature.symbol, 0, it.temperature::fromCelsius) }),
    Rpm(same("rpm", 0)),
    Speed({ ShownUnit(it.speed.symbol, 0, it.speed::fromKilometresPerHour) }),
    Distance({ ShownUnit(it.distance.symbol, 0, it.distance::fromKilometres) }),
    DegreesBeforeTopDeadCentre(same("° before top dead centre", 1)),
    GramsPerSecond(same("g/s", 1)),
    Volts(same("V", 2)),
    ;

    fun shownIn(units: Units): ShownUnit = scale(units)
}

class ShownUnit(val symbol: String, val decimals: Int, private val fromSae: (Double) -> Double) {
    fun of(saeValue: Double): Double = fromSae(saeValue)
}

private fun same(symbol: String, decimals: Int): (Units) -> ShownUnit = { ShownUnit(symbol, decimals) { saeValue -> saeValue } }
