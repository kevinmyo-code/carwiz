package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals

class UnitsTest {
    @Test
    fun usCustomaryUnitsAreMilesMilesPerHourAndFahrenheit() {
        val units = Units.UsCustomary
        assertEquals(listOf("mi", "mph", "°F"), listOf(units.distance.symbol, units.speed.symbol, units.temperature.symbol))
        assertEquals(listOf("miles", "miles per hour", "degrees Fahrenheit"), listOf(units.distance.spoken, units.speed.spoken, units.temperature.spoken))
    }

    @Test
    fun metricUnitsAreKilometresKilometresPerHourAndCelsius() {
        val units = Units.Metric
        assertEquals(listOf("km", "km/h", "°C"), listOf(units.distance.symbol, units.speed.symbol, units.temperature.symbol))
        assertEquals(
            listOf("kilometres", "kilometres per hour", "degrees Celsius"),
            listOf(units.distance.spoken, units.speed.spoken, units.temperature.spoken),
        )
    }

    @Test
    fun anOdometerInMilesIsShownInWholeMilesOrKilometres() {
        assertEquals(64_000, Units.UsCustomary.distance.fromMiles(Miles(64_000)))
        assertEquals(102_998, Units.Metric.distance.fromMiles(Miles(64_000)))
    }

    @Test
    fun anOdometerInKilometresIsStoredInWholeMiles() {
        assertEquals(Miles(76_712), DistanceUnit.Kilometres.toMiles(123_456.7))
    }

    @Test
    fun aDistanceInKilometresIsShownInMilesOrLeftAsIs() {
        assertEquals(62.1371, Units.UsCustomary.distance.fromKilometres(100.0), 1e-4)
        assertEquals(100.0, Units.Metric.distance.fromKilometres(100.0))
    }

    @Test
    fun aSpeedInKilometresPerHourIsShownInMilesPerHourOrLeftAsIs() {
        assertEquals(62.1371, Units.UsCustomary.speed.fromKilometresPerHour(100.0), 1e-4)
        assertEquals(100.0, Units.Metric.speed.fromKilometresPerHour(100.0))
    }

    @Test
    fun aTemperatureInCelsiusIsShownInFahrenheitOrLeftAsIs() {
        assertEquals(194.0, Units.UsCustomary.temperature.fromCelsius(90.0), 1e-9)
        assertEquals(-40.0, Units.UsCustomary.temperature.fromCelsius(-40.0), 1e-9)
        assertEquals(32.0, Units.UsCustomary.temperature.fromCelsius(0.0), 1e-9)
        assertEquals(90.0, Units.Metric.temperature.fromCelsius(90.0))
    }
}
