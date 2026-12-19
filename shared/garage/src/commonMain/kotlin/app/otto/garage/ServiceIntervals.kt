package app.otto.garage

import app.otto.model.Miles
import app.otto.model.ServiceItem

@ConsistentCopyVisibility
data class ServiceInterval private constructor(val miles: Miles?, val months: Int?) {
    companion object {
        val MILES = 100..100_000
        val MONTHS = 1..120

        fun of(miles: Miles?, months: Int?): ServiceInterval? = when {
            miles == null && months == null -> null
            miles != null && miles.value !in MILES -> null
            months != null && months !in MONTHS -> null
            else -> ServiceInterval(miles, months)
        }
    }
}

object ServiceIntervals {
    val DUE_SOON_MILES = Miles(500)
    const val DUE_SOON_DAYS = 30

    fun of(item: ServiceItem): ServiceInterval = when (item) {
        ServiceItem.OilChange -> every(5_000, months = 6)
        ServiceItem.TireRotation -> every(6_000, months = 6)
        ServiceItem.BrakePads -> every(25_000, months = 24)
    }

    private fun every(miles: Int, months: Int): ServiceInterval = checkNotNull(ServiceInterval.of(Miles(miles), months)) { "the default interval $miles mi or $months months is in range" }
}
