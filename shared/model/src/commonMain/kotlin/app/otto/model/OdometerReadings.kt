package app.otto.model

data class OdometerConflict(val told: OdometerReading, val car: OdometerReading)

@ConsistentCopyVisibility
data class OdometerReadings private constructor(val told: OdometerReading?, val car: OdometerReading?) {
    val newest: OdometerReading?
        get() = listOfNotNull(told, car).maxByOrNull { it.at }

    val conflict: OdometerConflict?
        get() {
            val told = told ?: return null
            val car = car ?: return null
            val (older, newer) = if (told.at <= car.at) told to car else car to told
            return if (checkOdometer(newer.miles, older, newer.at) == OdometerCheck.Plausible) null else OdometerConflict(told, car)
        }

    val current: OdometerReading?
        get() = if (conflict != null) car else newest

    operator fun plus(reading: OdometerReading): OdometerReadings = when (reading.source) {
        OdometerSource.Car -> OdometerReadings(told, reading)
        OdometerSource.Told -> OdometerReadings(reading, car)
    }

    companion object {
        val None = OdometerReadings(null, null)

        fun of(vararg readings: OdometerReading?): OdometerReadings = readings.filterNotNull().fold(None, OdometerReadings::plus)
    }
}
