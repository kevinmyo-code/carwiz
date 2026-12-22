package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading

internal sealed interface LinkedCar {
    data object Unknown : LinkedCar

    data class Own(val car: CarId) : LinkedCar

    data object Unclaimed : LinkedCar

    data object Guest : LinkedCar
}

internal data class CallCarMark(val guestCalls: Int)

internal val LinkedCar.own: CarId? get() = (this as? LinkedCar.Own)?.car

internal fun LinkedCar.whenReading(use: ScanUse, garage: Garage): LinkedCar = when (use) {
    is ScanUse.Own -> use.target?.let(LinkedCar::Own) ?: unlessItGivesItsVin(garage)
    is ScanUse.Guest -> LinkedCar.Unclaimed
}

internal fun LinkedCar.unlessItGivesItsVin(garage: Garage): LinkedCar =
    if (this is LinkedCar.Own && garage.car(car)?.givesItsVin() == true) LinkedCar.Unknown else this

internal fun Garage.carOnLink(linked: LinkedCar, vin: Vin?): CarId? = when (linked) {
    is LinkedCar.Own -> linked.car.takeIf { vin != null || car(it) != null } ?: selectedCarThatGivesNoVin()
    LinkedCar.Unknown -> selectedCarThatGivesNoVin()
    LinkedCar.Unclaimed, LinkedCar.Guest -> null
}

private fun Garage.selectedCarThatGivesNoVin(): CarId? = ownCar?.let(::car)?.takeUnless { it.givesItsVin() }?.id

private fun SavedCar.givesItsVin(): Boolean = vin != null && scans.lastOrNull()?.reads?.vin !is Reading.NotRead
