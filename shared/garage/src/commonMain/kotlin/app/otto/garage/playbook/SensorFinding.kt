package app.otto.garage.playbook

enum class SensorReading { PinnedLow, PinnedHigh, NotRising, InRange }

data class SensorFinding(val sensor: Sensor, val reading: SensorReading) : Finding {
    override val said: String get() = sensor.words.said(reading)
}

internal data class SensorRead(val lowest: Double, val highest: Double, val atIdle: Double, val atRev: Double?) {
    companion object {
        fun of(idle: List<Double>, rev: List<Double>?): SensorRead {
            val all = idle + rev.orEmpty()
            return SensorRead(lowest = all.min(), highest = all.max(), atIdle = idle.average(), atRev = rev?.average())
        }
    }
}

private class SensorRow(val reading: SensorReading, val matches: (Sensor, SensorRead) -> Boolean)

private val SENSOR_TABLE = listOf(
    SensorRow(SensorReading.PinnedLow) { sensor, read -> read.highest <= sensor.lowRail },
    SensorRow(SensorReading.PinnedHigh) { sensor, read -> read.lowest >= sensor.highRail },
    SensorRow(SensorReading.NotRising) { sensor, read ->
        read.atRev != null && sensor.leastRevRise != null && read.atRev - read.atIdle < sensor.leastRevRise
    },
    SensorRow(SensorReading.InRange) { _, _ -> true },
)

internal fun sensorReading(sensor: Sensor, read: SensorRead): SensorReading = SENSOR_TABLE.first { it.matches(sensor, read) }.reading
