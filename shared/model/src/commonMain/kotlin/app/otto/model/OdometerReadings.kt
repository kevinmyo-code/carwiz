package app.otto.model

import kotlin.time.Instant

data class OdometerConflict(val told: OdometerReading, val car: OdometerReading, val confirmed: Boolean)

enum class EstimateBasis { DistanceCount, RecordedDrives }

data class OdometerEstimate(val reading: OdometerReading, val basis: EstimateBasis)

data class BeforeService(val told: OdometerReading?)

@ConsistentCopyVisibility
data class OdometerReadings private constructor(
    val told: OdometerReading?,
    val car: OdometerReading?,
    val conflictConfirmed: Boolean,
    val counted: CountedDistance? = null,
    val driven: DrivenDistance? = null,
    val beforeService: BeforeService? = null,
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

    private val estimateFromCount: OdometerEstimate?
        get() {
            val told = told ?: return null
            val counted = counted?.takeIf { it.startsAt(told) } ?: return null
            return estimate(told, counted.kilometres, counted.last.at, EstimateBasis.DistanceCount)
        }

    private val estimateFromDrives: OdometerEstimate?
        get() {
            val told = told ?: return null
            val driven = driven?.takeIf { it.startsAt(told) } ?: return null
            return estimate(told, driven.kilometres.toInt(), driven.lastDrive.heard, EstimateBasis.RecordedDrives)
        }

    val estimated: OdometerEstimate?
        get() = listOfNotNull(estimateFromCount, estimateFromDrives).maxByOrNull { it.reading.miles.value }

    val estimate: OdometerReading?
        get() = estimated?.reading

    internal val lastKnownInFull: OdometerReading?
        get() = estimateFromCount?.reading ?: newest

    val current: OdometerReading?
        get() = estimate ?: lastRead

    operator fun plus(reading: OdometerReading): OdometerReadings = when (reading.source) {
        OdometerSource.Car -> copy(car = reading, conflictConfirmed = conflictConfirmed && inLineWithLastCarReading(reading), counted = null, driven = null).settled()
        OdometerSource.Told -> copy(told = reading, conflictConfirmed = true, beforeService = null).settled()
        OdometerSource.Estimated -> error("an estimate is worked out from the told reading and never saved as one")
    }

    fun goesByTheCarOver(told: OdometerReading): Boolean = (this + told).conflict != null

    fun movedByService(reading: OdometerReading): OdometerReadings {
        val stillReplayed = beforeService?.takeUnless { told?.isOld(reading.at) == true }
        return (this + reading).copy(beforeService = stillReplayed ?: BeforeService(told))
    }

    fun correctedByService(reading: OdometerReading): OdometerReadings = (this + reading).copy(beforeService = beforeService)

    fun counting(count: DistanceCount): OdometerReadings =
        if (car != null) this else copy(counted = counted?.plus(count, told) ?: CountedDistance.first(count, told))

    fun driving(drive: DriveSince): OdometerReadings =
        if (car != null || told?.at != drive.reading) this else copy(driven = driven?.plus(drive) ?: DrivenDistance(drive))

    fun replacing(
        told: OdometerReading? = this.told,
        car: OdometerReading? = this.car,
        conflictConfirmed: Boolean = this.conflictConfirmed,
        beforeService: BeforeService? = this.beforeService.takeIf { told == this.told },
    ): OdometerReadings = saved(told, car, conflictConfirmed, counted, driven, beforeService)

    fun withoutDistances(): OdometerReadings = copy(counted = null, driven = null)

    private fun estimate(told: OdometerReading, kilometres: Int, at: Instant, basis: EstimateBasis): OdometerEstimate? {
        if (car != null || kilometres <= 0 || at <= told.at) return null
        val miles = Miles(told.miles.value + DistanceUnit.Kilometres.toMiles(kilometres).value)
        return OdometerEstimate(OdometerReading(miles, at, OdometerSource.Estimated), basis)
    }

    private fun inLineWithLastCarReading(reading: OdometerReading): Boolean =
        car?.let { checkOdometer(reading.miles, it, reading.at) == OdometerCheck.Plausible } ?: false

    private val awaitsWhatWasTold: Boolean get() = told == null && car != null

    private fun settled(): OdometerReadings = if (conflict != null || awaitsWhatWasTold) this else copy(conflictConfirmed = false)

    companion object {
        val None = OdometerReadings(null, null, conflictConfirmed = false)

        fun of(vararg readings: OdometerReading?): OdometerReadings = readings.filterNotNull().fold(None, OdometerReadings::plus)

        fun saved(
            told: OdometerReading?,
            car: OdometerReading?,
            conflictConfirmed: Boolean,
            counted: CountedDistance? = null,
            driven: DrivenDistance? = null,
            beforeService: BeforeService? = null,
        ): OdometerReadings =
            OdometerReadings(
                told?.takeIf { it.source == OdometerSource.Told },
                car?.takeIf { it.source == OdometerSource.Car },
                conflictConfirmed,
                counted,
                driven,
                beforeService.takeIf { told != null },
            ).settled()
    }
}
