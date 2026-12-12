package app.otto.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

enum class CriticalDetail { Make, Model, Year, Engine, Fuel, Odometer }

sealed interface CriticalGap {
    data class Missing(val detail: CriticalDetail) : CriticalGap
    data class StaleOdometer(val last: OdometerReading) : CriticalGap
}

private val ODOMETER_MAX_AGE = 30.days
private const val ODOMETER_MAX_MILES = 1_000

private val carDetails: List<Pair<CriticalDetail, (CarDetails) -> Any?>> = listOf(
    CriticalDetail.Make to CarDetails::make,
    CriticalDetail.Model to CarDetails::model,
    CriticalDetail.Year to CarDetails::year,
    CriticalDetail.Engine to CarDetails::engine,
    CriticalDetail.Fuel to CarDetails::fuel,
)

fun criticalGaps(details: CarDetails?, odometer: OdometerReading?, now: Instant, milesNow: Miles?): List<CriticalGap> =
    carDetails.filter { (_, read) -> details?.let(read) == null }.map { (detail, _) -> CriticalGap.Missing(detail) } +
        listOfNotNull(odometerGap(odometer, now, milesNow))

private fun odometerGap(last: OdometerReading?, now: Instant, milesNow: Miles?): CriticalGap? = when {
    last == null -> CriticalGap.Missing(CriticalDetail.Odometer)
    now - last.at > ODOMETER_MAX_AGE -> CriticalGap.StaleOdometer(last)
    milesNow != null && milesNow.value - last.miles.value > ODOMETER_MAX_MILES -> CriticalGap.StaleOdometer(last)
    else -> null
}
