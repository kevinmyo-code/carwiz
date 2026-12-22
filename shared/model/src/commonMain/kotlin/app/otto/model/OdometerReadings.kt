package app.otto.model

data class OdometerConflict(val told: OdometerReading, val car: OdometerReading, val confirmed: Boolean)

@ConsistentCopyVisibility
data class OdometerReadings private constructor(val told: OdometerReading?, val car: OdometerReading?, val conflictConfirmed: Boolean) {
    val newest: OdometerReading?
        get() = listOfNotNull(told, car).maxByOrNull { it.at }

    val conflict: OdometerConflict?
        get() {
            val told = told ?: return null
            val car = car ?: return null
            val (older, newer) = if (told.at <= car.at) told to car else car to told
            if (checkOdometer(newer.miles, older, newer.at) == OdometerCheck.Plausible) return null
            return OdometerConflict(told, car, conflictConfirmed)
        }

    val current: OdometerReading?
        get() = if (conflict != null) car else newest

    operator fun plus(reading: OdometerReading): OdometerReadings = when (reading.source) {
        OdometerSource.Car -> OdometerReadings(told, reading, conflictConfirmed && inLineWithLastCarReading(reading)).settled()
        OdometerSource.Told -> OdometerReadings(reading, car, conflictConfirmed = true).settled()
    }

    private fun inLineWithLastCarReading(reading: OdometerReading): Boolean =
        car?.let { checkOdometer(reading.miles, it, reading.at) == OdometerCheck.Plausible } ?: false

    private val awaitsWhatWasTold: Boolean get() = told == null && car != null

    private fun settled(): OdometerReadings = if (conflict != null || awaitsWhatWasTold) this else copy(conflictConfirmed = false)

    companion object {
        val None = OdometerReadings(null, null, conflictConfirmed = false)

        fun of(vararg readings: OdometerReading?): OdometerReadings = readings.filterNotNull().fold(None, OdometerReadings::plus)

        fun saved(told: OdometerReading?, car: OdometerReading?, conflictConfirmed: Boolean): OdometerReadings =
            OdometerReadings(told?.takeIf { it.source == OdometerSource.Told }, car?.takeIf { it.source == OdometerSource.Car }, conflictConfirmed).settled()
    }
}
