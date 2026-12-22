package app.otto.garage.guide

import app.otto.model.CarDetails
import app.otto.model.RUN_OUTDOORS

class RepairGuides(val all: List<RepairGuide>) {
    init {
        val repeated = all.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "each repair guide id is used once, but these repeat: ${repeated.joinToString()}" }
    }

    fun forCar(car: CarDetails): List<RepairGuide> = all.filter { it.fits(car) }

    fun named(id: String): RepairGuide? = all.firstOrNull { it.id == id }
}

private val EVERY_GUIDE =
    BMW_REPAIR_GUIDES + JEEP_REPAIR_GUIDES + FORD_REPAIR_GUIDES + HONDA_REPAIR_GUIDES +
        BMW_CLASSIC_REPAIR_GUIDES + BMW_B_SERIES_REPAIR_GUIDES +
        HONDA_TUNER_REPAIR_GUIDES + HONDA_CLASSIC_REPAIR_GUIDES + HONDA_TIMING_BELT_GUIDES + HONDA_CLASSIC_SERVICE_GUIDES +
        HONDA_TUNER_REPAIR_GUIDES + HONDA_K_SERIES_REPAIR_GUIDES + HONDA_K_SERIES_DRIVETRAIN_GUIDES +
        MAZDA_REPAIR_GUIDES + SUZUKI_REPAIR_GUIDES +
        HONDA_TUNER_REPAIR_GUIDES + MAZDA_REPAIR_GUIDES + MIATA_REPAIR_GUIDES +
        MIATA_GEAR_OIL_GUIDES + MX5_REPAIR_GUIDES + SUZUKI_REPAIR_GUIDES +
        MITSUBISHI_REPAIR_GUIDES + NISSAN_REPAIR_GUIDES
        HONDA_TUNER_REPAIR_GUIDES + MAZDA_REPAIR_GUIDES + SUZUKI_REPAIR_GUIDES +
        MITSUBISHI_REPAIR_GUIDES + NISSAN_REPAIR_GUIDES +
        NISSAN_KA24E_REPAIR_GUIDES + NISSAN_SR20_REPAIR_GUIDES + NISSAN_CA18DET_REPAIR_GUIDES +
        NISSAN_S14_REPAIR_GUIDES + NISSAN_CLUTCH_REPAIR_GUIDES

val checkedRepairGuides = RepairGuides(
    EVERY_GUIDE.map { guide -> if (guide.runsTheEngine) guide.copy(cautions = guide.cautions + RUN_OUTDOORS) else guide },
)
