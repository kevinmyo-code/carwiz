package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading

internal sealed interface LinkedCar {
    data object NotHeard : LinkedCar

    data object VinDamaged : LinkedCar

    data object NoVin : LinkedCar

    data object NotClaimed : LinkedCar

    data class GaveVin(val vin: Vin) : LinkedCar

    data class Named(val car: CarId) : LinkedCar

    data class Guest(val vin: Vin?) : LinkedCar
}

internal val LinkedCar.givenVin: Vin?
    get() = when (this) {
        is LinkedCar.GaveVin -> vin
        is LinkedCar.Guest -> vin
        else -> null
    }

internal fun Scan.withVinGivenBy(linked: LinkedCar): Scan =
    linked.givenVin?.takeIf { vin == null }?.let { copy(reads = reads.copy(vin = Reading.Read(it))) } ?: this

internal fun LinkedCar.hearing(noVin: Reading.NotRead): LinkedCar = when (this) {
    LinkedCar.NotHeard, LinkedCar.VinDamaged -> if (noVin == Reading.NotRead.NoData) LinkedCar.NoVin else LinkedCar.VinDamaged
    else -> this
}

internal fun LinkedCar.whenReading(use: ScanUse, garage: Garage): LinkedCar = when (use) {
    is ScanUse.Own -> if (this is LinkedCar.GaveVin || this is LinkedCar.Guest) this else use.target?.let(LinkedCar::Named) ?: this
    is ScanUse.Guest -> if (garage.carThatGaveVin(this) != null) this else LinkedCar.Guest(givenVin)
}

internal fun LinkedCar.scannedFor(page: CarId, garage: Garage): LinkedCar = when (this) {
    LinkedCar.NotHeard, LinkedCar.VinDamaged, LinkedCar.NoVin, LinkedCar.NotClaimed -> if (garage.givesNoVin(page)) LinkedCar.Named(page) else this
    is LinkedCar.GaveVin, is LinkedCar.Named, is LinkedCar.Guest -> this
}

internal fun Garage.carThatGaveVin(linked: LinkedCar): SavedCar? = linked.givenVin?.let(::carWith)

internal fun Garage.carOn(linked: LinkedCar, lastRead: CarId?): CarId? = when (linked) {
    is LinkedCar.GaveVin -> carThatGaveVin(linked)?.id
    is LinkedCar.Named -> linked.car.takeIf { car(it) != null } ?: carThatGivesNoVin(lastRead)
    LinkedCar.NoVin -> carThatGivesNoVin(lastRead)
    LinkedCar.VinDamaged -> ownCar?.takeIf { if (lastRead?.let(::car) == null) givesNoVin(it) else it == lastRead }
    LinkedCar.NotHeard, LinkedCar.NotClaimed, is LinkedCar.Guest -> null
}

internal fun Garage.givesNoVin(car: CarId): Boolean = car(car)?.givesItsVin() == false

internal fun Garage.isAnotherCarThan(car: SavedCar, linked: LinkedCar, vinReadNow: Vin?): Boolean {
    val vin = vinReadNow ?: linked.givenVin
    val owner = vin?.let(::carWith)
    return when {
        owner != null -> owner.id != car.id
        linked is LinkedCar.Guest -> true
        vin != null -> car.vin != null
        linked is LinkedCar.Named -> car(linked.car) != null && linked.car != car.id
        else -> false
    }
}

private fun Garage.carThatGivesNoVin(lastRead: CarId?): CarId? =
    listOfNotNull(ownCar, lastRead).firstOrNull(::givesNoVin).takeUnless { selected is SelectedCar.AnotherCar }

private fun SavedCar.givesItsVin(): Boolean =
    vin != null && scans.map { it.reads.vin }.lastOrNull { it is Reading.Read || it == Reading.NotRead.NoData } != Reading.NotRead.NoData
