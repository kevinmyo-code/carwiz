package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading

internal sealed interface LinkedCar {
    data object NotHeard : LinkedCar

    data object VinUnclear : LinkedCar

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
    LinkedCar.NotHeard, LinkedCar.VinUnclear -> if (noVin == Reading.NotRead.NoData) LinkedCar.NoVin else LinkedCar.VinUnclear
    else -> this
}

internal fun LinkedCar.whenReading(use: ScanUse, garage: Garage): LinkedCar = when (use) {
    is ScanUse.Own -> named(use.target)
    is ScanUse.Connect -> named(use.target?.takeIf(garage::givesNoVin))
    is ScanUse.Guest -> if (garage.carThatGaveVin(this) != null) this else LinkedCar.Guest(givenVin)
}

private fun LinkedCar.named(target: CarId?): LinkedCar =
    if (this is LinkedCar.GaveVin || this is LinkedCar.Guest) this else target?.let(LinkedCar::Named) ?: this

internal fun LinkedCar.scannedFor(page: CarId, garage: Garage): LinkedCar = when (this) {
    is LinkedCar.GaveVin, is LinkedCar.Guest -> this
    LinkedCar.NotHeard, LinkedCar.VinUnclear, LinkedCar.NoVin, LinkedCar.NotClaimed, is LinkedCar.Named ->
        if (garage.givesNoVin(page)) LinkedCar.Named(page) else this
}

internal fun Garage.carThatGaveVin(linked: LinkedCar): SavedCar? = linked.givenVin?.let(::carWith)

internal fun Garage.carOn(linked: LinkedCar, lastRead: CarId?): CarId? = when (linked) {
    is LinkedCar.GaveVin -> carThatGaveVin(linked)?.id
    is LinkedCar.Named -> linked.car.takeIf { car(it) != null } ?: carThatGivesNoVin(lastRead)
    LinkedCar.NoVin -> carThatGivesNoVin(lastRead)
    LinkedCar.VinUnclear -> ownCar?.takeIf { if (lastRead?.let(::car) == null) givesNoVin(it) else it == lastRead }
    LinkedCar.NotHeard, LinkedCar.NotClaimed, is LinkedCar.Guest -> null
}

internal fun Garage.givesNoVin(car: CarId): Boolean = car(car)?.let { it.vin == null || it.vinAnswer() == Reading.NotRead.NoData } == true

internal fun Garage.gaveItsVin(car: CarId): Boolean = car(car)?.vinAnswer() is Reading.Read

internal fun Garage.isSameCar(one: LinkedCar, other: LinkedCar, lastRead: CarId?): Boolean {
    val car = carOn(one, lastRead)
    return car == carOn(other, lastRead) && (car != null || one.givenVin == other.givenVin)
}

private fun Garage.carThatGivesNoVin(lastRead: CarId?): CarId? =
    listOfNotNull(ownCar, lastRead).firstOrNull(::givesNoVin).takeUnless { selected is SelectedCar.AnotherCar }

private fun SavedCar.vinAnswer(): Reading<Vin>? = scans.map { it.reads.vin }.lastOrNull { it is Reading.Read || it == Reading.NotRead.NoData }
