package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.NumberedEngine

data class EngineFamily(val name: String, val cars: List<CarMatch>, val engine: NumberedEngine, val numbering: OwnerReports)

object EngineFamilies {
    val all: List<EngineFamily> =
        listOf(BMW_M52, BMW_M52TU, BMW_M54, BMW_N52, BMW_N54_N55, BMW_B58, JEEP_4_0, JEEP_PENTASTAR, FORD_ECOBOOST_TRUCK, FORD_ECOBOOST_CAR, FORD_COYOTE, FORD_TRITON, HONDA_K20_K24, HONDA_R18, HONDA_J35)

    fun of(car: CarDetails): EngineFamily? = all.firstOrNull { family -> family.cars.any { it.fits(car) } }
}
