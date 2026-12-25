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

    internal val lastRead: Flow<CarId?> = record.map { it.lastRead }.distinctUntilChanged()

    internal val isUnread: Flow<Boolean> = record.map { it.car == LinkedCar.NotHeard }.distinctUntilChanged()

    internal val places: Flow<AdapterPlace> = combine(record, garage.garage) { record, saved -> record.place(saved ?: Garage()) }.distinctUntilChanged()

    internal fun placesFor(page: CarId): Flow<AdapterPlace> = combine(record, garage.garage) { record, saved -> record.placeFor(page, saved ?: Garage()) }.distinctUntilChanged()

    internal val callMark: CallCarMark get() = record.value.mark

    internal val isCallOnGuest: Boolean get() = record.value.callOnGuest

    internal fun place(garage: Garage = saved): AdapterPlace = record.value.place(garage)

    internal fun mayBeInAnotherCar(garage: Garage): Boolean = record.value.mayBeInAnotherCar(garage)

    internal fun garageCar(): CarId? = record.value.garageCar(saved)

    internal fun driveCar(): DriveCar = when (linked) {
        is LinkedCar.GaveVin, is LinkedCar.Named, is LinkedCar.Guest -> garageCar()?.let(DriveCar::Sure) ?: DriveCar.NotInGarage
        LinkedCar.NotHeard, LinkedCar.VinUnclear, LinkedCar.NoVin, LinkedCar.NotClaimed -> DriveCar.Likely(garageCar())
    }

    internal fun isInGuest(vin: Vin?): Boolean = linked == LinkedCar.Guest(vin)

    internal fun ownCarInDoubt(): CarId? = record.value.ownCarInDoubt(saved)

    internal fun confirmInGuest(): Boolean = record.getAndUpdate { if (it.ownCarInDoubt(saved) == null) it else it.withGuest(vin = null) }.ownCarInDoubt(saved) != null

    internal fun isLastReadGone(garage: Garage): Boolean = garage.isGone(record.value.lastRead)

    internal fun heardCar(): HeardCar? = record.value.heardCar(saved)

    internal fun garageCarGiving(vin: Reading<Vin>): CarId? = record.value.hearing(vin, saved).garageCar(saved)

    internal fun connectTarget(garage: Garage): CarId? = record.value.connectTarget(garage)

    internal fun targetOf(use: ScanUse, vin: Reading<Vin>): CarId? = record.value.hearing(vin, saved).targetOf(use, saved)

    internal fun restore(lastRead: CarId?) = record.update { it.copy(lastRead = it.lastRead ?: lastRead) }

    internal fun linkOpened() = record.update {
        it.copy(link = it.link + 1, car = if (it.callOnGuest && it.beforeDrop is LinkedCar.Guest) LinkedCar.Guest(vin = null) else LinkedCar.NotHeard, readOnLink = null)
    }

    internal fun linkDropped() = record.update { it.copy(car = LinkedCar.NotHeard, beforeDrop = it.beforeDrop ?: it.car, readOnLink = null) }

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

    internal fun fits(scan: Scan, car: CarId): Boolean {
        val vin = scan.vin ?: return true
        return saved.car(car)?.takes(vin, decodeOf(vin)) != false
    }

    internal fun readAsGuest(vin: Vin?) = record.update { it.withGuest(vin ?: it.car.givenVin) }

    internal fun named(own: CarId) = record.update { it.copy(car = it.car as? LinkedCar.GaveVin ?: LinkedCar.Named(own), lastRead = own, readOnLink = own) }

    internal fun filed(on: CarId) = record.update { it.copy(lastRead = on, readOnLink = on) }

    internal fun unclaimed() = change { if (car is LinkedCar.GaveVin || car is LinkedCar.Named || car is LinkedCar.Guest) car else LinkedCar.NotClaimed }

    internal fun callOnGuest() = record.update { it.copy(callOnGuest = true, mark = CallCarMark(it.mark.guestCalls + 1)) }

    internal fun callOnOwnCar() = record.update { it.copy(callOnGuest = false) }

    internal fun forget() = record.update { Record(link = it.link, mark = it.mark) }

    private fun change(next: Record.() -> LinkedCar) = record.update { it.copy(car = it.next()) }

    private data class Record(
        val link: Int = 0,
        val car: LinkedCar = LinkedCar.NotHeard,
        val beforeDrop: LinkedCar? = null,
        val lookup: VinLookup? = null,
        val lastRead: CarId? = null,
        val readOnLink: CarId? = null,
        val guestVins: Set<Vin> = emptySet(),
        val callOnGuest: Boolean = false,
        val mark: CallCarMark = CallCarMark(0),
    ) {
        fun garageCar(garage: Garage): CarId? = garage.carOn(car, lastRead)

        fun heardCar(garage: Garage): HeardCar? =
            if (car == LinkedCar.NotHeard || car == LinkedCar.VinUnclear) null else HeardCar(link, garage.identityOf(car, lastRead))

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
            LinkedCar.NoVin -> garageCar(garage) ?: garage.ownCar?.takeUnless(garage::gaveItsVin)
            LinkedCar.NotClaimed -> garage.ownCar?.takeUnless(garage::gaveItsVin)
            LinkedCar.NotHeard, LinkedCar.VinUnclear, is LinkedCar.GaveVin, is LinkedCar.Guest -> garage.ownCar
        }

        fun place(garage: Garage): AdapterPlace =
            if (beforeDrop?.let { garage.placeOf(it, lastRead, lookup) } is AdapterPlace.AnotherCar) AdapterPlace.NotReadYet else garage.placeOf(car, lastRead, lookup)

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
            val wasInAnother = lastRead != null && lastRead != picked && garage.car(lastRead) != null
            return wasInAnother || car != LinkedCar.VinUnclear && garage.gaveItsVin(picked)
        }

        fun movedSinceDrop(vin: Reading<Vin>, garage: Garage): Boolean =
            beforeDrop != null && garage.identityOf(beforeDrop, lastRead) != garage.identityOf(hearing(vin, garage).car, lastRead)

        fun withGuest(vin: Vin?) = copy(car = LinkedCar.Guest(vin), guestVins = guestVins + setOfNotNull(vin))

        fun hearing(vin: Reading<Vin>, garage: Garage): Record = when (vin) {
            is Reading.NotRead -> copy(car = car.hearing(vin))
            is Reading.Read if garage.carWith(vin.value) == null && isGuests(vin.value) -> withGuest(vin.value)
            is Reading.Read -> copy(car = LinkedCar.GaveVin(vin.value))
        }

        private fun isGuests(vin: Vin): Boolean = vin in guestVins || when (car) {
            is LinkedCar.Guest -> true
            is LinkedCar.GaveVin, is LinkedCar.Named -> false
            LinkedCar.NotHeard, LinkedCar.VinUnclear, LinkedCar.NoVin, LinkedCar.NotClaimed -> callOnGuest
        }
    }
}
