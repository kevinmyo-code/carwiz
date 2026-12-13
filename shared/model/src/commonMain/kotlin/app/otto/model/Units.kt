package app.otto.model

import kotlin.math.roundToInt

enum class Units(val distance: DistanceUnit, val speed: SpeedUnit, val temperature: TemperatureUnit) {
    UsCustomary(DistanceUnit.Miles, SpeedUnit.MilesPerHour, TemperatureUnit.Fahrenheit),
    Imperial(DistanceUnit.Miles, SpeedUnit.MilesPerHour, TemperatureUnit.Celsius),
    Metric(DistanceUnit.Kilometres, SpeedUnit.KilometresPerHour, TemperatureUnit.Celsius),
    ;

    companion object {
        private val BY_REGION = mapOf("US" to UsCustomary, "GB" to Imperial)

        fun ofRegion(region: String): Units = BY_REGION[region.uppercase()] ?: Metric
    }
}

private const val KILOMETRES_PER_MILE = 1.609344

enum class DistanceUnit(val symbol: String, val spoken: String, private val perMile: Double) {
    Miles("mi", "miles", 1.0),
    Kilometres("km", "kilometres", KILOMETRES_PER_MILE),
    ;

    fun fromMiles(distance: Miles): Int = (distance.value * perMile).roundToInt()

    fun toMiles(distance: Int): Miles = toMiles(distance.toDouble())

    fun toMiles(distance: Double): Miles = Miles((distance / perMile).roundToInt())

    fun fromKilometres(distance: Double): Double = distance * perMile / KILOMETRES_PER_MILE
}

enum class SpeedUnit(val symbol: String, val spoken: String, private val perKilometrePerHour: Double) {
    MilesPerHour("mph", "miles per hour", 1 / KILOMETRES_PER_MILE),
    KilometresPerHour("km/h", "kilometres per hour", 1.0),
    ;

    fun fromKilometresPerHour(speed: Double): Double = speed * perKilometrePerHour
}

enum class TemperatureUnit(val symbol: String, val spoken: String, private val perDegreeCelsius: Double, private val atZeroCelsius: Double) {
    Fahrenheit("°F", "degrees Fahrenheit", 1.8, 32.0),
    Celsius("°C", "degrees Celsius", 1.0, 0.0),
    ;

    fun fromCelsius(temperature: Double): Double = temperature * perDegreeCelsius + atZeroCelsius
}
