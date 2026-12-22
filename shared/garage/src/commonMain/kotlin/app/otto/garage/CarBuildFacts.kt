package app.otto.garage

import app.otto.model.BuildFacts
import app.otto.model.CarId
import kotlin.time.Instant

fun SavedCar.buildFacts(): BuildFacts? {
    val built = (decode as? VinDecode.Decoded)?.details?.withTurbosFrom(vin) ?: return null
    val facts = BuildFacts(built.model ?: built.make, built.engine, built.build)
    return facts.takeIf { with(it.build) { it.engine ?: plant ?: horsepower ?: drive ?: cab ?: transmission } != null }
}

fun SavedCar.buildFactsToTell(): BuildFacts? {
    val certain = (decode as? VinDecode.Decoded)?.warnings.orEmpty().isEmpty()
    if (buildFactsToldAt != null || scans.isEmpty() || !certain) return null
    return buildFacts()?.takeIf { it.build.plant != null || it.build.horsepower != null }
}

fun Garage.buildFactsTold(id: CarId, at: Instant): Garage = changeCar(id) { it.copy(buildFactsToldAt = at) }
