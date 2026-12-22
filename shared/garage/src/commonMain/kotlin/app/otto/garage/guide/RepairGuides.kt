package app.otto.garage.guide

import app.otto.model.CarDetails

class RepairGuides(val all: List<RepairGuide>) {
    init {
        val repeated = all.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "each repair guide id is used once, but these repeat: ${repeated.joinToString()}" }
    }

    fun forCar(car: CarDetails): List<RepairGuide> = all.filter { it.fits(car) }

    fun named(id: String): RepairGuide? = all.firstOrNull { it.id == id }
}

val checkedRepairGuides = RepairGuides(
    BMW_REPAIR_GUIDES + JEEP_REPAIR_GUIDES + FORD_REPAIR_GUIDES + HONDA_REPAIR_GUIDES +
        BMW_CLASSIC_REPAIR_GUIDES + BMW_B_SERIES_REPAIR_GUIDES +
        HONDA_TUNER_REPAIR_GUIDES + MAZDA_REPAIR_GUIDES + SUZUKI_REPAIR_GUIDES +
        MITSUBISHI_REPAIR_GUIDES + NISSAN_REPAIR_GUIDES,
)
