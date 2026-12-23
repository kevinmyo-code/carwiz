package app.otto.garage.playbook

import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Induction
import kotlin.math.abs

data class CarMatch(
    val make: String,
    val models: Set<String>,
    val years: IntRange,
    val liters: Double? = null,
    val fuel: Fuel? = null,
    val induction: Induction? = null,
    val exceptTrims: Set<String> = emptySet(),
) {
    init {
        require(models.isNotEmpty()) { "a car match names at least one model of $make" }
    }

    fun fits(car: CarDetails): Boolean =
        car.make?.sameNameAs(make) == true &&
            car.year?.let { it in years } == true &&
            isNamed(car) &&
            (liters == null || (car.engine as? Engine.Combustion)?.liters?.let { abs(it - liters) < LITERS_TOLERANCE } == true) &&
            (fuel == null || car.fuel == fuel) &&
            (induction == null || (car.engine as? Engine.Combustion)?.induction == induction) &&
            car.build.trim !in exceptTrims

    private fun isNamed(car: CarDetails): Boolean {
        val said = car.model ?: return false
        return hasModel(said) || car.year?.let { withoutChassisCode(make, said, it) }?.let(::hasModel) == true
    }

    private fun hasModel(name: String): Boolean = models.any { it.sameNameAs(name) }

    private companion object {
        const val LITERS_TOLERANCE = 0.05
    }
}
