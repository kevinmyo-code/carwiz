package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading
import app.otto.obd.SinceClearedAsk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal data class CallCarMark(val guestCalls: Int)

internal data class HeardCar(val link: Int, val car: LinkedCar)

class CarOnAdapter(private val garage: SavedGarage, private val movedToAnotherCar: () -> Unit = {}) {
    private val record = MutableStateFlow(Record())
    private val saved: Garage get() = garage.garage.value ?: Garage()

    internal val linked: LinkedCar get() = record.value.car

    internal val visit: Int get() = record.value.link

    internal fun isStillIn(offer: ScanState.NewCar): Boolean = offer.visit == visit

    internal val guesses: List<VinGuess> get() = record.value.guesses

    internal val waiting: Flow<Map<Vin, WaitingReads>> = record.map { it.waiting }.distinctUntilChanged()

    internal val dongles: Flow<List<DongleRead>> = record.map { it.dongles }.distinctUntilChanged()

    internal val donglesNow: List<DongleRead> get() = record.value.dongles

    internal val isUnread: Flow<Boolean> = record.map { it.car == LinkedCar.NotHeard }.distinctUntilChanged()

    internal val places: Flow<AdapterPlace> = combine(record, garage.garage) { record, saved -> record.place(saved ?: Garage()) }.distinctUntilChanged()

    internal fun placesFor(page: CarId): Flow<AdapterPlace> = combine(record, garage.garage) { record, saved -> record.placeFor(page, saved ?: Garage()) }.distinctUntilChanged()

    internal val callMark: CallCarMark get() = record.value.mark

    internal val isCallOnGuest: Boolean get() = record.value.callOnGuest

    internal fun place(garage: Garage = saved): AdapterPlace = record.value.place(garage)

    internal fun mayBeInAnotherCar(garage: Garage): Boolean = record.value.mayBeInAnotherCar(garage)

    internal fun garageCar(): CarId? = record.value.garageCar(saved)

    internal fun driveCar(): DriveCar = when (val car = linked) {
        is LinkedCar.GaveVin -> garageCar()?.let(DriveCar::Sure) ?: DriveCar.New(car.vin)
        is LinkedCar.Named, is LinkedCar.Guest -> garageCar()?.let(DriveCar::Sure) ?: DriveCar.NotInGarage
        LinkedCar.NotHeard, LinkedCar.VinUnclear, LinkedCar.NoVin, LinkedCar.NotClaimed -> DriveCar.Likely(garageCar())
    }

    internal fun isInGuest(vin: Vin?): Boolean = linked == LinkedCar.Guest(vin)

    internal fun ownCarInDoubt(): CarId? = record.value.ownCarInDoubt(saved)

    internal fun confirmInGuest(): Boolean = record.getAndUpdate { if (it.ownCarInDoubt(saved) == null) it else it.withGuest(vin = null) }.ownCarInDoubt(saved) != null

    internal fun heardCar(): HeardCar? = record.value.heardCar(saved)

    internal fun isInNoKnownCar(): Boolean = !isCallOnGuest && place().let { it is AdapterPlace.UnknownCar && linked == LinkedCar.NoVin }

    internal fun garageCarGiving(vin: Reading<Vin>): CarId? = record.value.hearing(vin, saved).garageCar(saved)

    internal fun connectTarget(garage: Garage): CarId? = record.value.connectTarget(garage)

    internal fun targetOf(use: ScanUse, vin: Reading<Vin>): CarId? = record.value.hearing(vin, saved).targetOf(use, saved)

    internal fun restore(link: SavedLink) = record.update {
        val saved = link.others + listOfNotNull(link.lastRead?.let { car -> DongleRead(link.adapter, car) })
        it.copy(adapter = it.adapter ?: link.adapter, dongles = saved.filterNot { read -> it.dongles.carOf(read.adapter) != null } + it.dongles)
    }

    internal fun linkOpened(adapter: NearbyAdapter?) = record.update {
        it.onNewLink().copy(link = it.link + 1).copy(adapter = adapter, car = if (it.callOnGuest && it.beforeDrop?.linked is LinkedCar.Guest) LinkedCar.Guest(vin = null) else LinkedCar.NotHeard)
    }

    internal fun linkDropped() = record.update { it.onNewLink().copy(car = LinkedCar.NotHeard, beforeDrop = it.beforeDrop ?: it.heard(saved)) }

    internal fun putAway(adapter: NearbyAdapter) = record.update { it.copy(dongles = it.dongles.putAway(adapter)) }

    internal fun reading(use: ScanUse, since: CallCarMark) =
        change { car.whenReading(if (mark == since) use else ScanUse.Guest(SinceClearedAsk.Skip), saved) }

    internal fun scannedFor(page: CarId) = change { car.scannedFor(page, saved) }

    internal fun answered(vin: Reading<Vin>) {
        val garage = saved
        val last = record.getAndUpdate { it.hearing(vin, garage).copy(beforeDrop = null) }
        if (last.movedSinceDrop(vin, garage)) movedToAnotherCar()
    }

    internal fun decodeOf(vin: Vin): VinDecode? = record.value.lookup?.takeIf { it.vin == vin }?.decode

    internal fun lookedUp(vin: Vin, decode: VinDecode) = record.update { it.copy(lookup = VinLookup(vin, decode)) }

    internal fun readAsGuest(vin: Vin?) = record.update { it.withGuest(vin ?: it.car.givenVin) }

    internal fun named(own: CarId) = record.update { it.reading(own).copy(car = it.car as? LinkedCar.GaveVin ?: LinkedCar.Named(own)) }

    internal fun filed(on: CarId) = record.update { it.reading(on) }

    internal fun guessed(car: CarId, scan: Scan) = record.update {
        if (scan.vin == null) it.copy(guesses = it.guesses + VinGuess(car, scan.at)).settingGuessesAside(saved) else it
    }

    internal fun waits(vin: Vin, drive: UnfiledDrive) = record.update {
        val reads = it.waiting[vin] ?: WaitingReads().takeIf { saved.carWith(vin) != null } ?: return@update it
        it.copy(waiting = it.waiting + (vin to reads.with(drive)))
    }

    internal fun filedWaiting(vin: Vin, reads: WaitingReads) = record.update { if (it.waiting[vin] == reads) it.copy(waiting = it.waiting - vin) else it }

    internal fun forgetWaiting(vin: Vin?) = record.update { if (vin == null) it else it.copy(waiting = it.waiting - vin) }

    internal fun corrected(vin: Vin?) = record.update { if (vin != null && saved.carWith(vin) != null) it.copy(guesses = emptyList()) else it }

    internal fun unclaimed() = change { if (car is LinkedCar.GaveVin || car is LinkedCar.Named || car is LinkedCar.Guest) car else LinkedCar.NotClaimed }

    internal fun callOnGuest() = record.update { it.copy(callOnGuest = true, mark = CallCarMark(it.mark.guestCalls + 1)) }

    internal fun callOnOwnCar() = record.update { it.copy(callOnGuest = false) }

    internal fun forget() = record.update { Record(link = it.link, mark = it.mark) }

    private fun change(next: Record.() -> LinkedCar) = record.update { it.copy(car = it.next()) }

    private data class Record(
        val link: Int = 0,
        val car: LinkedCar = LinkedCar.NotHeard,
        val beforeDrop: LinkRead? = null,
        val lookup: VinLookup? = null,
        val adapter: NearbyAdapter? = null,
        val dongles: List<DongleRead> = emptyList(),
        val guesses: List<VinGuess> = emptyList(),
        val waiting: Map<Vin, WaitingReads> = emptyMap(),
        val unansweredVins: Int = 0,
        val readOnLink: CarId? = null,
        val guestVins: Set<Vin> = emptySet(),
        val callOnGuest: Boolean = false,
        val mark: CallCarMark = CallCarMark(0),
    ) {
        val lastRead: CarId? get() = dongles.carOf(adapter)

        fun onNewLink() = copy(readOnLink = null, guesses = emptyList(), unansweredVins = 0)

        fun reading(own: CarId) = copy(dongles = dongles.reading(adapter, own), readOnLink = own)

        fun garageCar(garage: Garage): CarId? = stayedIn(garage) ?: garage.carOn(car, lastRead)

        private fun stayedIn(garage: Garage): CarId? =
            readOnLink?.takeIf { car == LinkedCar.NoVin && garage.givesNoVin(it) && garage.selected !is SelectedCar.AnotherCar }

        fun heard(garage: Garage): LinkRead =
            LinkRead(car, garageCar(garage), garage.isGone(lastRead), surelyNoVin = car == LinkedCar.NotClaimed || car == LinkedCar.NoVin && unansweredVins >= SURE_AFTER)

        private fun identity(garage: Garage): LinkedCar = heard(garage).identity

        fun heardCar(garage: Garage): HeardCar? =
            if (car == LinkedCar.NotHeard) null else HeardCar(link, identity(garage))

        fun targetOf(use: ScanUse, garage: Garage): CarId? = when {
            car is LinkedCar.Guest -> null
            use is ScanUse.Connect -> connectTarget(garage)
            else -> use.target
        }

        fun ownCarInDoubt(garage: Garage): CarId? = when (car) {
            is LinkedCar.GaveVin, is LinkedCar.Guest -> null
            is LinkedCar.Named -> car.car
            LinkedCar.NotHeard, LinkedCar.VinUnclear, LinkedCar.NoVin, LinkedCar.NotClaimed -> readOnLink
        }?.takeIf { garage.car(it) != null }

        fun connectTarget(garage: Garage): CarId? = when (car) {
            is LinkedCar.Named -> garageCar(garage)
            LinkedCar.NoVin -> garageCar(garage) ?: garage.ownCar?.takeUnless(garage::mustGiveItsVin)
            LinkedCar.NotClaimed -> garage.ownCar?.takeUnless(garage::mustGiveItsVin)
            LinkedCar.NotHeard, LinkedCar.VinUnclear, is LinkedCar.GaveVin, is LinkedCar.Guest -> garage.ownCar
        }

        fun place(garage: Garage): AdapterPlace =
            if (lastHeard(garage)?.let { garage.placeOf(it, lookup) } is AdapterPlace.AnotherCar) AdapterPlace.NotReadYet else garage.placeOf(heard(garage), lookup)

        fun placeFor(page: CarId, garage: Garage): AdapterPlace {
            val asPicked = place(garage)
            if (garage.ownCar == page || asPicked == AdapterPlace.NotReadYet) return asPicked
            val on = garageCar(garage)?.let(garage::car)
            return when {
                on != null -> if (on.id == page) AdapterPlace.PickedCar else AdapterPlace.GarageCar(on)
                car is LinkedCar.Guest -> AdapterPlace.GuestCar
                car is LinkedCar.GaveVin -> asPicked as? AdapterPlace.UnknownCar ?: AdapterPlace.UnknownCar(lookup?.takeIf { it.vin == car.vin }?.read)
                else -> AdapterPlace.NotReadYet
            }
        }

        fun mayBeInAnotherCar(garage: Garage): Boolean {
            val picked = garage.ownCar ?: return false
            if (place(garage) != AdapterPlace.CarWithoutVin) return false
            val wasInAnother = lastRead?.let(garage::car)?.let { it.id != picked } == true
            return wasInAnother || car != LinkedCar.VinUnclear && garage.mustGiveItsVin(picked)
        }

        fun movedSinceDrop(vin: Reading<Vin>, garage: Garage): Boolean =
            lastHeard(garage)?.let { it.identity != hearing(vin, garage).identity(garage) } == true

        private fun lastHeard(garage: Garage): LinkRead? = beforeDrop?.let { it.copy(on = it.on ?: garage.carOn(it.linked, lastRead)) }

        fun withGuest(vin: Vin?) = copy(car = LinkedCar.Guest(vin), guestVins = guestVins + setOfNotNull(vin), waiting = waiting - setOfNotNull(vin))

        fun hearing(vin: Reading<Vin>, garage: Garage): Record = when (vin) {
            is Reading.NotRead -> copy(car = car.hearing(vin), unansweredVins = if (vin == Reading.NotRead.NoData) unansweredVins + 1 else unansweredVins)
            is Reading.Read if garage.carWith(vin.value) == null && isGuests(vin.value) -> withGuest(vin.value)
            is Reading.Read -> copy(car = LinkedCar.GaveVin(vin.value)).settingGuessesAside(garage)
        }

        fun settingGuessesAside(garage: Garage): Record {
            val new = (car as? LinkedCar.GaveVin)?.vin?.takeIf { garage.carWith(it) == null } ?: return this
            return copy(guesses = emptyList(), waiting = waiting + (new to (waiting[new] ?: WaitingReads()).with(guesses, garage)))
        }

        private fun isGuests(vin: Vin): Boolean = vin in guestVins || when (car) {
            is LinkedCar.Guest -> true
            is LinkedCar.GaveVin, is LinkedCar.Named -> false
            LinkedCar.NotHeard, LinkedCar.VinUnclear, LinkedCar.NoVin, LinkedCar.NotClaimed -> callOnGuest
        }

        private companion object {
            const val SURE_AFTER = 3
        }
    }
}
