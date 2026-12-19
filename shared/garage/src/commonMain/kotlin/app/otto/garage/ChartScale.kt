package app.otto.garage

import app.otto.obd.LiveUnit

internal class ChartScale(values: List<Double>, unit: LiveUnit) {
    private val low: Double
    private val high: Double

    init {
        val lowest = values.minOrNull() ?: 0.0
        val highest = values.maxOrNull() ?: 0.0
        val half = maxOf(highest - lowest, SMALLEST_SPAN[unit] ?: 0.0) / 2
        low = (lowest + highest) / 2 - half
        high = (lowest + highest) / 2 + half
    }

    fun y(value: Double): Double = if (high == low) MIDDLE else (value - low) / (high - low)

    private companion object {
        const val MIDDLE = 0.5
        val SMALLEST_SPAN = mapOf(
            LiveUnit.FuelTrim to 10.0,
            LiveUnit.Temperature to 20.0,
            LiveUnit.Speed to 40.0,
            LiveUnit.Volts to 1.0,
        )
    }
}
