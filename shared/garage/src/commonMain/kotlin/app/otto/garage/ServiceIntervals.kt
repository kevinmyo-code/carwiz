package app.otto.garage

import app.otto.model.Miles
import app.otto.model.ServiceItem

data class ServiceInterval(val miles: Miles, val months: Int)

object ServiceIntervals {
    val DUE_SOON_MILES = Miles(500)
    const val DUE_SOON_DAYS = 30

    fun of(item: ServiceItem): ServiceInterval = when (item) {
        ServiceItem.OilChange -> ServiceInterval(Miles(5_000), months = 6)
        ServiceItem.TireRotation -> ServiceInterval(Miles(6_000), months = 6)
        ServiceItem.BrakePads -> ServiceInterval(Miles(25_000), months = 24)
    }
}
