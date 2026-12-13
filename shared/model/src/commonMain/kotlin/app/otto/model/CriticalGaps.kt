package app.otto.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

enum class CriticalDetail { Make, Model, Year, Engine, Fuel, Odometer }

sealed interface CriticalGap {
    val detail: CriticalDetail

    data class Missing(override val detail: CriticalDetail) : CriticalGap

    data class StaleOdometer(val last: OdometerReading) : CriticalGap {
        override val detail get() = CriticalDetail.Odometer
    }
}

private val ODOMETER_MAX_AGE = 30.days
private const val ODOMETER_MAX_MILES = 1_000
private val ASK_AGAIN_AFTER_NOT_KNOWN = 30.days

private val carDetails: List<Pair<CriticalDetail, (CarDetails) -> Any?>> = listOf(
    CriticalDetail.Make to CarDetails::make,
    CriticalDetail.Model to CarDetails::model,
    CriticalDetail.Year to CarDetails::year,
    CriticalDetail.Engine to CarDetails::engine,
    CriticalDetail.Fuel to CarDetails::fuel,
)

fun CarDetails.known(): Set<CriticalDetail> = carDetails.filter { (_, read) -> read(this) != null }.map { (detail, _) -> detail }.toSet()

fun criticalGaps(details: CarDetails?, odometer: OdometerReading?, notKnown: Map<CriticalDetail, Instant>, now: Instant, milesNow: Miles?): List<CriticalGap> =
    unknown(details, odometer, now, milesNow).filterNot { stillNotKnown(it.detail, notKnown, now) }

fun notKnownDetails(details: CarDetails?, odometer: OdometerReading?, notKnown: Map<CriticalDetail, Instant>, now: Instant, milesNow: Miles?): List<CriticalDetail> =
    unknown(details, odometer, now, milesNow).map { it.detail }.filter { stillNotKnown(it, notKnown, now) }

private fun unknown(details: CarDetails?, odometer: OdometerReading?, now: Instant, milesNow: Miles?): List<CriticalGap> =
    carDetails.filter { (_, read) -> details?.let(read) == null }.map { (detail, _) -> CriticalGap.Missing(detail) } +
        listOfNotNull(odometerGap(odometer, now, milesNow))

private fun stillNotKnown(detail: CriticalDetail, notKnown: Map<CriticalDetail, Instant>, now: Instant): Boolean =
    notKnown[detail]?.let { said -> now - said <= askAgainAfter(detail) } ?: false

private fun askAgainAfter(detail: CriticalDetail): Duration = when (detail) {
    CriticalDetail.Odometer -> ODOMETER_MAX_AGE
    else -> ASK_AGAIN_AFTER_NOT_KNOWN
}

private fun odometerGap(last: OdometerReading?, now: Instant, milesNow: Miles?): CriticalGap? = when {
    last == null -> CriticalGap.Missing(CriticalDetail.Odometer)
    now - last.at > ODOMETER_MAX_AGE -> CriticalGap.StaleOdometer(last)
    milesNow != null && milesNow.value - last.miles.value > ODOMETER_MAX_MILES -> CriticalGap.StaleOdometer(last)
    else -> null
}
