package app.otto.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

data class DistanceCount(val kilometres: Int, val at: Instant)

data class CountedDistance(val last: DistanceCount, val since: Instant? = null, val kilometres: Int = 0) {
    fun startsAt(reading: OdometerReading): Boolean = since?.toEpochMilliseconds() == reading.at.toEpochMilliseconds()

    internal fun plus(count: DistanceCount, told: OdometerReading?): CountedDistance = when {
        count.at <= last.at -> this
        told == null -> CountedDistance(count)
        startsAt(told) -> last.kilometresTo(count)?.let { copy(last = count, kilometres = kilometres + it) } ?: this
        else -> started(told, last, count)
    }

    companion object {
        private val COUNT_FITS_A_READING_WITHIN = 7.days

        internal fun first(count: DistanceCount, told: OdometerReading?): CountedDistance =
            CountedDistance(count, since = told?.at?.takeIf { count.fits(told) })

        private fun started(told: OdometerReading, before: DistanceCount, count: DistanceCount): CountedDistance {
            val driven = before.kilometresTo(count)
            val beforeIsNearer = before.awayFrom(told) < count.awayFrom(told)
            return if (beforeIsNearer && before.fits(told) && driven != null) CountedDistance(count, told.at, driven) else first(count, told)
        }

        private fun DistanceCount.awayFrom(reading: OdometerReading) = (at - reading.at).absoluteValue

        private fun DistanceCount.fits(reading: OdometerReading): Boolean = awayFrom(reading) <= COUNT_FITS_A_READING_WITHIN

        private fun DistanceCount.kilometresTo(next: DistanceCount): Int? {
            val clearedBetween = next.kilometres < kilometres
            val driven = if (clearedBetween) next.kilometres else next.kilometres - kilometres
            return driven.takeIf { DistanceUnit.Kilometres.toMiles(it).value <= mostMilesBetween(at, next.at) }
        }
    }
}
