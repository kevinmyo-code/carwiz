package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.DistanceCount
import app.otto.model.DriveSince
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.UserName
import app.otto.model.Vin
import app.otto.model.known
import app.otto.obd.AdapterProfile
import app.otto.obd.CarScan
import app.otto.obd.Reading
import kotlin.time.Instant

data class Scan(val at: Instant, val reads: CarScan) {
    val vin: Vin? get() = (reads.vin as? Reading.Read)?.value
}

data class SavedCar(
    val id: CarId,
    val name: String,
    val vin: Vin?,
    val scans: List<Scan>,
    val decode: VinDecode? = null,
    val odometers: OdometerReadings = OdometerReadings.None,
    val told: CarDetails = CarDetails.None,
    val notKnown: Map<CriticalDetail, Instant> = emptyMap(),
    val maintenance: MaintenanceLog = MaintenanceLog(),
    val clears: List<CodeClear> = emptyList(),
    val diagnoses: List<Diagnosis> = emptyList(),
    val syncedAs: AccountCarId? = null,
    val nameByOtto: Boolean = name == UNNAMED_CAR,
    val buildFactsToldAt: Instant? = null,
    val buildSheet: BuildSheet? = null,
    val receivedAt: Instant? = null,
    val sent: SentCar? = null,
) {
    val details: CarDetails
        get() = if (holdsAnotherCarsVin) told else told.orElse(decode?.details ?: CarDetails.None).withTurbosFrom(vin)

    internal fun scanned(scan: Scan): SavedCar =
        copy(scans = scans + scan.carryingFrameFrom(scans.lastOrNull())).readFromCar(scan).judged(scan)

    internal fun readFromCar(scan: Scan): SavedCar = (scan.odometerFromCar()?.let { readFromCar(it, scan.at) } ?: this).counting(scan)

    private fun counting(scan: Scan): SavedCar {
        val counted = scan.reads.kilometresCounted?.takeIf { scan.vin != null && scan.vin == vin } ?: return this
        return copy(odometers = odometers.counting(DistanceCount(counted.highest, scan.at, counted.computers)))
    }

    internal fun drove(drive: RecordedDrive): SavedCar {
        val told = odometers.told ?: return this
        return copy(odometers = odometers.driving(DriveSince(told.at, drive.started, drive.ended, drive.kilometresSince(told.at))))
    }

    internal fun readFromCar(read: OdometerFromCar, at: Instant): SavedCar {
        if (read.vin != vin) return this
        return carReading(read.odometer, at)?.let(::readOdometer) ?: this
    }

    internal fun readOdometer(reading: OdometerReading): SavedCar = withOdometers(odometers + reading)

    internal fun withOdometers(known: OdometerReadings): SavedCar = copy(odometers = known, notKnown = notKnown - CriticalDetail.Odometer)

    internal fun withVin(new: Vin?): SavedCar = if (new == vin) this else copy(
        vin = new,
        decode = null,
        odometers = if (vinSource == VinSource.Car) odometers.withoutDistances() else odometers,
        buildFactsToldAt = null,
        buildSheet = buildSheet?.takeIf { vin == null && it.fits(new) },
    )
}

sealed interface Received {
    data class Saved(val garage: Garage, val car: CarId) : Received
    data class UnknownCar(val scan: Scan, val couldBe: List<SavedCar>) : Received
}

data class Garage(
    val cars: List<SavedCar> = emptyList(),
    val selected: SelectedCar? = null,
    val adapters: Map<String, AdapterProfile> = emptyMap(),
    val introduced: Boolean = false,
    val userName: UserName = UserName.NotAsked,
) {
    val ownCar: CarId? get() = (selected as? SelectedCar.Own)?.car

    fun car(id: CarId): SavedCar? = cars.firstOrNull { it.id == id }

    fun add(id: CarId, name: String, vin: Vin? = null, scans: List<Scan> = emptyList()): Garage =
        copy(cars = cars + scans.fold(SavedCar(id, name, vin, emptyList()), SavedCar::scanned), selected = SelectedCar.Own(id))

    fun addScanned(id: CarId, name: String, vin: Vin?, scan: Scan): Garage =
        add(id, name, vin, listOf(scan)).handingOver(vin, id).copy(selected = scannedSelection(id))

    fun rename(id: CarId, name: String): Garage = change(id) { it.named(name, byOtto = false) }

    fun delete(id: CarId): Garage {
        val left = cars.filterNot { it.id == id }
        return copy(cars = left, selected = selected.keeping(selected.kept.takeIf { it != id } ?: left.firstOrNull()?.id))
    }

    fun decoded(id: CarId, vin: Vin, decode: VinDecode): Garage {
        val before = car(id)?.details ?: return this
        return change(id) { if (it.vin == vin && decode.replaces(it.decode)) it.copy(decode = decode) else it }.namedAfter(id, before)
    }

    fun tell(id: CarId, heard: CarDetails): Garage =
        change(id) { it.copy(told = heard.orElse(it.told), notKnown = it.notKnown - heard.known()) }

    fun notKnown(id: CarId, details: Set<CriticalDetail>, at: Instant): Garage =
        change(id) { it.copy(notKnown = it.notKnown + details.associateWith { at }) }

    fun readOdometer(id: CarId, reading: OdometerReading): Garage =
        change(id) { it.readOdometer(reading) }

    fun readOdometerFromCar(read: OdometerFromCar, at: Instant): Garage {
        val owner = carWith(read.vin) ?: return this
        return change(owner.id) { it.readFromCar(read, at) }
    }

    internal fun drove(drive: RecordedDrive): Garage = change(drive.car) { it.drove(drive) }

    fun carWith(vin: Vin): SavedCar? = cars.firstOrNull { it.vin == vin && !it.holdsAnotherCarsVin }

    fun rememberAdapter(address: String, profile: AdapterProfile): Garage = copy(adapters = adapters + (address to profile))

    fun introduce(): Garage = copy(introduced = true)

    fun name(name: UserName): Garage = copy(userName = name)

    fun select(id: CarId): Garage = if (car(id) == null) this else copy(selected = SelectedCar.Own(id))

    fun selectAnotherCar(): Garage = copy(selected = SelectedCar.AnotherCar(selected.kept))

    fun returnToOwnCar(): Garage = copy(selected = selected.kept?.let(SelectedCar::Own))

    fun receive(scan: Scan, target: FilingTarget?): Received {
        val filing = filingFor(scan.vin, target) ?: return Received.UnknownCar(scan, cars.filter { it.couldTake(scan.vin) || it.vin == scan.vin || scan.vin?.let(it::hasMistyped) == true })
        val owner = filing.car.id
        val garage = change(owner) { filing.filed(scan) }.handingOver(scan.vin, owner)
        return Received.Saved(garage.copy(selected = scannedSelection(owner)), owner)
    }

    fun refresh(scan: Scan, onAdapter: CarId?, ask: RefreshAsk = RefreshAsk.Timer): Garage {
        if (scan.reads.stored !is Reading.Read) return this
        val saved = receive(scan, refreshTarget(scan.vin, onAdapter, ask)) as? Received.Saved ?: return this
        val before = car(saved.car)
        val keepsLastScan = ask == RefreshAsk.Timer && before?.awaitsFirstScanAfterAFix() == false &&
            before.scans.lastOrNull()?.reads?.findings() == saved.garage.car(saved.car)?.scans?.lastOrNull()?.reads?.findings()
        val filed = if (keepsLastScan) change(saved.car) { it.readFromCar(scan).judged(scan) }.handingOver(scan.vin, saved.car) else saved.garage
        return filed.copy(selected = selected)
    }

    internal fun refreshTarget(vin: Vin?, onAdapter: CarId?, ask: RefreshAsk): FilingTarget? = when {
        vin == null -> onAdapter?.let(FilingTarget::OnAdapter)
        ask is RefreshAsk.User -> FilingTarget.UserPicked(ask.car)
        else -> ownCar?.let(FilingTarget::Selected)
    }

    internal fun filingFor(vin: Vin?, target: FilingTarget?): Filing? {
        vin?.let(::carWith)?.let { return Filing.VinMatch(it) }
        val car = target?.car?.let(::car)?.takeIf { it.couldTake(vin) } ?: return null
        return when (target) {
            is FilingTarget.UserPicked -> Filing.UserPicked(car)
            is FilingTarget.OnAdapter -> Filing.OnAdapter(car).takeIf { vin == null }
            is FilingTarget.Selected -> Filing.Selected(car)
        }
    }

    internal fun ownsVinOf(scan: Scan): Boolean = scan.vin?.let(::carWith) != null

    internal fun handingOver(vin: Vin?, to: CarId): Garage {
        val mixedUp = cars.filter { vin != null && it.id != to && it.vin == vin && it.holdsAnotherCarsVin }
        if (vin == null || mixedUp.isEmpty()) return this
        val moved = mixedUp.flatMap { car -> car.scans.filter { it.vin == vin } }
        return copy(
            cars = cars.map {
                when {
                    it.id == to -> it.copy(scans = (moved + it.scans).distinct().sortedBy(Scan::at))
                    it in mixedUp -> it.withoutReadsOf(vin)
                    else -> it
                }
            },
        )
    }

    private fun scannedSelection(car: CarId): SelectedCar =
        if (selected is SelectedCar.AnotherCar) SelectedCar.AnotherCar(returnsTo = car) else SelectedCar.Own(car)

    private fun SavedCar.couldTake(read: Vin?): Boolean = vin == null || read == null

    private fun change(id: CarId, edit: (SavedCar) -> SavedCar): Garage =
        copy(cars = cars.map { if (it.id == id) edit(it) else it })
}
