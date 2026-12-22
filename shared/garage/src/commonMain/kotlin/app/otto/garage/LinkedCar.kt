package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading

internal sealed interface LinkedCar {
    data class NotNamed(val lastRead: LastRead = LastRead.Unknown) : LinkedCar

    data class GaveVin(val vin: Vin) : LinkedCar

    data class Picked(val car: CarId) : LinkedCar

    data class Guest(val vin: Vin?) : LinkedCar
}

internal sealed interface LastRead {
    data object Unknown : LastRead

    data class Own(val car: CarId) : LastRead

    data object Unclaimed : LastRead
}

internal val LinkedCar.givenVin: Vin?
    get() = when (this) {
        is LinkedCar.GaveVin -> vin
        is LinkedCar.Guest -> vin
        is LinkedCar.Picked, is LinkedCar.NotNamed -> null
    }

internal fun Scan.withVinGivenBy(linked: LinkedCar): Scan =
    linked.givenVin?.takeIf { vin == null }?.let { copy(reads = reads.copy(vin = Reading.Read(it))) } ?: this

internal fun LinkedCar.whenReading(use: ScanUse, garage: Garage): LinkedCar = when (use) {
    is ScanUse.Own -> when (this) {
        is LinkedCar.GaveVin, is LinkedCar.Guest -> this
        is LinkedCar.Picked -> LinkedCar.Picked(use.target ?: car)
        is LinkedCar.NotNamed -> use.target?.let(LinkedCar::Picked) ?: LinkedCar.NotNamed(lastRead.unlessItGivesItsVin(garage))
    }
    is ScanUse.Guest -> if (garage.carThatGaveVin(this) != null) this else LinkedCar.Guest(givenVin)
}

internal fun LastRead.unlessItGivesItsVin(garage: Garage): LastRead =
    if (this is LastRead.Own && garage.car(car)?.givesItsVin() == true) LastRead.Unknown else this

internal fun Garage.carThatGaveVin(linked: LinkedCar): SavedCar? = linked.givenVin?.let(::carWith)

internal fun Garage.lastReadBy(linked: LinkedCar): LastRead = when (linked) {
    is LinkedCar.NotNamed -> linked.lastRead
    is LinkedCar.Picked -> LastRead.Own(linked.car)
    is LinkedCar.GaveVin -> carWith(linked.vin)?.let { LastRead.Own(it.id) } ?: LastRead.Unclaimed
    is LinkedCar.Guest -> LastRead.Unclaimed
}

internal fun Garage.takesScanWithNoVin(linked: LinkedCar): CarId? = when (val last = lastReadBy(linked)) {
    is LastRead.Own -> last.car.takeIf { car(it) != null } ?: selectedCarThatGivesNoVin()
    LastRead.Unknown -> selectedCarThatGivesNoVin()
    LastRead.Unclaimed -> null
}

internal fun Garage.isAnotherCarThan(car: SavedCar, linked: LinkedCar, vinReadNow: Vin?): Boolean {
    val vin = vinReadNow ?: linked.givenVin
    val owner = vin?.let(::carWith)
    return when {
        owner != null -> owner.id != car.id
        linked is LinkedCar.Guest -> true
        vin != null -> car.vin != null
        linked is LinkedCar.Picked -> car(linked.car) != null && linked.car != car.id
        else -> false
    }
}

private fun Garage.selectedCarThatGivesNoVin(): CarId? = ownCar?.let(::car)?.takeUnless { it.givesItsVin() }?.id

private fun SavedCar.givesItsVin(): Boolean = vin != null && scans.lastOrNull()?.reads?.vin !is Reading.NotRead
