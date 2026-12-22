package app.otto.garage

import app.otto.garage.playbook.CarMatch
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Induction
import app.otto.model.Vin

private const val ENGINE_LETTER = 7
private const val TURBOCHARGED = 'G'
private val SOLD_WITH_AND_WITHOUT_TURBOS = CarMatch("Ford", setOf("F-150"), 2015..2016, liters = 3.5)

fun CarDetails.withTurbosFrom(vin: Vin?): CarDetails {
    val known = engine as? Engine.Combustion ?: return this
    val turbos = vin?.value?.get(ENGINE_LETTER) == TURBOCHARGED && SOLD_WITH_AND_WITHOUT_TURBOS.fits(this)
    return if (turbos && known.induction == null) copy(engine = known.copy(induction = Induction.Turbocharged)) else this
}
