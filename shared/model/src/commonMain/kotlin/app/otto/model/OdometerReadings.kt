package app.otto.model

data class OdometerConflict(val told: OdometerReading, val car: OdometerReading, val confirmed: Boolean)

@ConsistentCopyVisibility
data class OdometerReadings private constructor(
    val told: OdometerReading?,
    val car: OdometerReading?,
    val conflictConfirmed: Boolean,
    val counted: CountedDistance? = null,
) {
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

    val lastRead: OdometerReading?
        get() = if (conflict != null) car else newest

    val estimate: OdometerReading?
        get() {
            val told = told?.takeIf { car == null } ?: return null
            val counted = counted?.takeIf { it.startsAt(told) && it.kilometres > 0 && it.last.at > told.at } ?: return null
            return OdometerReading(Miles(told.miles.value + DistanceUnit.Kilometres.toMiles(counted.kilometres).value), counted.last.at, OdometerSource.Estimated)
        }

    val current: OdometerReading?
        get() = estimate ?: lastRead

    operator fun plus(reading: OdometerReading): OdometerReadings = when (reading.source) {
        OdometerSource.Car -> copy(car = reading, conflictConfirmed = conflictConfirmed && inLineWithLastCarReading(reading), counted = null).settled()
        OdometerSource.Told -> copy(told = reading, conflictConfirmed = true).settled()
        OdometerSource.Estimated -> error("an estimate is worked out from the told reading and never saved as one")
    }

    fun counting(count: DistanceCount): OdometerReadings =
        if (car != null) this else copy(counted = counted?.plus(count, told) ?: CountedDistance.first(count, told))

    fun notCounted(): OdometerReadings = copy(counted = null)

    private fun inLineWithLastCarReading(reading: OdometerReading): Boolean =
        car?.let { checkOdometer(reading.miles, it, reading.at) == OdometerCheck.Plausible } ?: false

    private val awaitsWhatWasTold: Boolean get() = told == null && car != null

    private fun settled(): OdometerReadings = if (conflict != null || awaitsWhatWasTold) this else copy(conflictConfirmed = false)

    companion object {
        val None = OdometerReadings(null, null, conflictConfirmed = false)

        fun of(vararg readings: OdometerReading?): OdometerReadings = readings.filterNotNull().fold(None, OdometerReadings::plus)

        fun saved(told: OdometerReading?, car: OdometerReading?, conflictConfirmed: Boolean, counted: CountedDistance? = null): OdometerReadings =
            OdometerReadings(told?.takeIf { it.source == OdometerSource.Told }, car?.takeIf { it.source == OdometerSource.Car }, conflictConfirmed, counted).settled()
    }
}
