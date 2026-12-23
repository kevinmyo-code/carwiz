package app.otto.ios

import app.otto.garage.SavedCar
import app.otto.garage.buildFacts
import app.otto.garage.buildFactsToTell
import app.otto.model.BuildFacts

class BuildView internal constructor(
    val plant: String?,
    val engine: EngineView?,
    val engineKind: String?,
    val horsepower: Int?,
    val drive: String?,
    val cab: String?,
    val gearbox: String?,
    val speeds: Int?,
)

class BuildOfferView internal constructor(val car: String?, val plant: String?, val horsepower: Int?)

internal fun buildView(car: SavedCar): BuildView? = car.buildFacts()?.let(::buildView)

internal fun buildOfferView(car: SavedCar): BuildOfferView? = car.buildFactsToTell()?.let { BuildOfferView(it.car, it.build.plant?.place, it.build.horsepower) }

internal fun buildView(facts: BuildFacts): BuildView = with(facts.build) {
    BuildView(plant?.place, facts.engine?.let(::engineView), facts.engineKind, horsepower, drive?.name, cab?.name, transmission?.gearbox?.name, transmission?.speeds)
}
