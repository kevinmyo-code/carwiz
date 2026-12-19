package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.UserName
import app.otto.model.Vin
import app.otto.model.known
import app.otto.obd.AdapterProfile
import app.otto.obd.CarScan
import app.otto.obd.Reading
import kotlin.time.Instant

data class Scan(val at: Instant, val reads: CarScan)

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
) {
    val details: CarDetails
        get() = told.orElse((decode as? VinDecode.Decoded)?.details ?: CarDetails.None)

    internal fun scanned(scan: Scan): SavedCar = copy(scans = scans + scan.carryingFrameFrom(scans.lastOrNull())).readFromCar(scan).judged(scan)

    internal fun readFromCar(scan: Scan): SavedCar = scan.odometerFromCar()?.let { readFromCar(it, scan.at) } ?: this

    internal fun readFromCar(read: OdometerFromCar, at: Instant): SavedCar {
        if (read.vin != vin) return this
        val reading = carReading(read.odometer, at) ?: return this
        return copy(odometers = odometers + reading, notKnown = notKnown - CriticalDetail.Odometer)
    }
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
        add(id, name, vin, listOf(scan)).copy(selected = scannedSelection(id))

    fun rename(id: CarId, name: String): Garage = change(id) { it.copy(name = name) }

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
        change(id) { it.copy(odometers = it.odometers + reading, notKnown = it.notKnown - CriticalDetail.Odometer) }

    fun readOdometerFromCar(read: OdometerFromCar, at: Instant): Garage {
        val owner = carWith(read.vin) ?: return this
        return change(owner.id) { it.readFromCar(read, at) }
    }

    fun carWith(vin: Vin): SavedCar? = cars.firstOrNull { it.vin == vin }

    fun rememberAdapter(address: String, profile: AdapterProfile): Garage = copy(adapters = adapters + (address to profile))

    fun introduce(): Garage = copy(introduced = true)

    fun name(name: UserName): Garage = copy(userName = name)

    fun select(id: CarId): Garage = if (car(id) == null) this else copy(selected = SelectedCar.Own(id))

    fun selectAnotherCar(): Garage = copy(selected = SelectedCar.AnotherCar(selected.kept))

    fun returnToOwnCar(): Garage = copy(selected = selected.kept?.let(SelectedCar::Own))

    fun receive(scan: Scan, target: FilingTarget?): Received {
        val vin = (scan.reads.vin as? Reading.Read)?.value
        val filing = filingFor(vin, target) ?: return Received.UnknownCar(scan, cars.filter { it.couldTake(vin) })
        val owner = filing.car.id
        val garage = change(owner) { filing.filed(scan, vin) }
        return Received.Saved(garage.copy(selected = scannedSelection(owner)), owner)
    }

    fun refresh(scan: Scan, lastRead: CarId?, firstScanDecode: VinDecode? = null): Garage {
        if (scan.reads.stored !is Reading.Read) return this
        val saved = receive(scan, lastRead?.let(FilingTarget::LastRead)) as? Received.Saved
            ?: firstScan(scan, firstScanDecode)
            ?: return this
        val nothingNew = car(saved.car)?.scans?.lastOrNull()?.reads?.findings() == saved.garage.car(saved.car)?.scans?.lastOrNull()?.reads?.findings()
        val filed = if (nothingNew) change(saved.car) { it.readFromCar(scan).judged(scan) } else saved.garage
        return filed.copy(selected = selected)
    }

    internal fun filingFor(vin: Vin?, target: FilingTarget?): Filing? {
        vin?.let(::carWith)?.let { return Filing.VinMatch(it) }
        val car = target?.car?.let(::car)?.takeIf { it.couldTake(vin) } ?: return null
        return when (target) {
            is FilingTarget.UserPicked -> Filing.UserPicked(car)
            is FilingTarget.LastRead -> Filing.LastRead(car).takeIf { vin == null }
            is FilingTarget.FirstScan -> Filing.FirstScan(car)
        }
    }

    fun firstScanCar(scan: Scan): SavedCar? {
        val vin = (scan.reads.vin as? Reading.Read)?.value ?: return null
        if (scan.reads.stored !is Reading.Read || carWith(vin) != null) return null
        return cars.singleOrNull()?.takeIf { it.vin == null && it.scans.isEmpty() }
    }

    private fun firstScan(scan: Scan, decode: VinDecode?): Received.Saved? {
        val decoded = decode as? VinDecode.Decoded ?: return null
        val car = firstScanCar(scan)?.takeIf { it.told.toldMatches(decoded.details) } ?: return null
        val vin = (scan.reads.vin as Reading.Read).value
        val saved = receive(scan, FilingTarget.FirstScan(car.id)) as? Received.Saved ?: return null
        return Received.Saved(saved.garage.decoded(car.id, vin, decoded), car.id)
    }

    internal fun ownsVinOf(scan: Scan): Boolean = (scan.reads.vin as? Reading.Read)?.value?.let(::carWith) != null

    internal fun hasNoCarWithVinOf(scan: Scan): Boolean {
        val vin = (scan.reads.vin as? Reading.Read)?.value ?: return false
        return scan.reads.stored is Reading.Read && carWith(vin) == null
    }

    private fun scannedSelection(car: CarId): SelectedCar =
        if (selected is SelectedCar.AnotherCar) SelectedCar.AnotherCar(returnsTo = car) else SelectedCar.Own(car)

    private fun SavedCar.couldTake(read: Vin?): Boolean = vin == null || read == null

    private fun change(id: CarId, edit: (SavedCar) -> SavedCar): Garage =
        copy(cars = cars.map { if (it.id == id) edit(it) else it })
}
