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
    is ScanUse.Own -> if (this is LinkedCar.GaveVin || this is LinkedCar.Guest) this else use.target?.let(LinkedCar::Named) ?: this
    is ScanUse.Connect -> this
    is ScanUse.Guest -> if (garage.carThatGaveVin(this) != null) this else LinkedCar.Guest(givenVin)
}

internal fun LinkedCar.scannedFor(page: CarId, garage: Garage): LinkedCar = when (this) {
    is LinkedCar.GaveVin, is LinkedCar.Guest -> this
    LinkedCar.NotHeard, LinkedCar.VinUnclear, LinkedCar.NoVin, LinkedCar.NotClaimed, is LinkedCar.Named ->
        if (garage.car(page) != null && !garage.gaveItsVin(page)) LinkedCar.Named(page) else this
}

internal fun Garage.carThatGaveVin(linked: LinkedCar): SavedCar? = linked.givenVin?.let(::carWith)

internal fun Garage.carOn(linked: LinkedCar, lastRead: CarId?): CarId? = when (linked) {
    is LinkedCar.GaveVin -> carThatGaveVin(linked)?.id
    is LinkedCar.Named -> linked.car.takeIf { car(it) != null } ?: carThatGivesNoVin(lastRead)
    LinkedCar.NoVin -> carThatGivesNoVin(lastRead)
    LinkedCar.VinUnclear -> ownCar?.takeIf { if (lastRead?.let(::car) == null) givesNoVin(it) else it == lastRead }
    LinkedCar.NotHeard, LinkedCar.NotClaimed, is LinkedCar.Guest -> null
}

internal fun Garage.isGone(lastRead: CarId?): Boolean = lastRead != null && car(lastRead) == null

internal fun Garage.givesNoVin(car: CarId): Boolean = car(car)?.let {
    val answer = it.vinAnswer()
    it.ownVin == null || answer == Reading.NotRead.NoData || answer == null && (it.details.year ?: EVERY_CAR_GIVES_ITS_VIN_FROM) < EVERY_CAR_GIVES_ITS_VIN_FROM
} == true

internal fun Garage.mustGiveItsVin(car: CarId): Boolean =
    gaveItsVin(car) || car(car)?.let { it.ownVin != null && !givesNoVin(car) && (it.details.year != null || cars.any { other -> givesNoVin(other.id) }) } == true

internal fun Garage.onlyCarWithNoVin(): SavedCar? = cars.singleOrNull { givesNoVin(it.id) }

internal fun Garage.gaveItsVin(car: CarId): Boolean = car(car)?.vinAnswer() is Reading.Read

private fun Garage.carThatGivesNoVin(lastRead: CarId?): CarId? =
    listOfNotNull(ownCar, lastRead).firstOrNull(::givesNoVin).takeUnless { selected is SelectedCar.AnotherCar }

private const val EVERY_CAR_GIVES_ITS_VIN_FROM = 2008

private fun SavedCar.vinAnswer(): Reading<Vin>? =
    scans.filterNot { holdsAnotherCarsVin && it.vin == vin }.map { it.reads.vin }.lastOrNull { it is Reading.Read || it == Reading.NotRead.NoData }
