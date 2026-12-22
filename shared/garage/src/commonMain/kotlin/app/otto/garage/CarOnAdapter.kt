package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.Reading
import app.otto.obd.SinceClearedAsk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal data class CallCarMark(val guestCalls: Int)

class CarOnAdapter(private val garage: SavedGarage) {
    private val record = MutableStateFlow(Record())
    private val saved: Garage get() = garage.garage.value ?: Garage()

    internal val linked: LinkedCar get() = record.value.car

    internal val lastRead: Flow<CarId?> = record.map { it.lastRead }.distinctUntilChanged()

    internal val callMark: CallCarMark get() = record.value.mark

    internal val isGuests: Boolean get() = record.value.let { it.callOnGuest || it.car is LinkedCar.Guest }

    internal fun ownCar(): CarId? = record.value.ownCar(saved)

    internal fun ownCarGiving(vin: Reading<Vin>): CarId? = record.value.hearing(vin, saved).ownCar(saved)

    internal fun carToConnect(): CarId? = when (linked) {
        is LinkedCar.Named, LinkedCar.NoVin -> ownCar()
        LinkedCar.NotClaimed -> saved.ownCar?.takeIf(saved::givesNoVin)
        LinkedCar.NotHeard, LinkedCar.VinDamaged, is LinkedCar.GaveVin, is LinkedCar.Guest -> saved.ownCar
    }

    internal fun restore(lastRead: CarId?) = record.update { it.copy(lastRead = it.lastRead ?: lastRead) }

    internal fun linkOpened() = change { if (callOnGuest) LinkedCar.Guest(vin = null) else LinkedCar.NotHeard }

    internal fun linkDropped() = change { LinkedCar.NotHeard }

    internal fun reading(use: ScanUse, since: CallCarMark) =
        change { car.whenReading(if (mark == since) use else ScanUse.Guest(SinceClearedAsk.Skip), saved) }

    internal fun scannedFor(page: CarId) = change { car.scannedFor(page, saved) }

    internal fun answered(vin: Reading<Vin>) = record.update { it.hearing(vin, saved) }

    internal fun readAsGuest(vin: Vin?) = record.update { it.withGuest(vin ?: it.car.givenVin) }

    internal fun named(own: CarId) = record.update { it.copy(car = it.car as? LinkedCar.GaveVin ?: LinkedCar.Named(own), lastRead = own) }

    internal fun filed(on: CarId) = record.update { it.copy(lastRead = on) }

    internal fun unclaimed() = change { if (car is LinkedCar.GaveVin || car is LinkedCar.Named || car is LinkedCar.Guest) car else LinkedCar.NotClaimed }

    internal fun callOnGuest() = record.update { it.copy(callOnGuest = true, mark = CallCarMark(it.mark.guestCalls + 1)) }

    internal fun callOnOwnCar() = record.update { it.copy(callOnGuest = false) }

    internal fun forget() = record.update { Record(mark = it.mark) }

    private fun change(next: Record.() -> LinkedCar) = record.update { it.copy(car = it.next()) }

    private data class Record(
        val car: LinkedCar = LinkedCar.NotHeard,
        val lastRead: CarId? = null,
        val guestVins: Set<Vin> = emptySet(),
        val callOnGuest: Boolean = false,
        val mark: CallCarMark = CallCarMark(0),
    ) {
        fun ownCar(garage: Garage): CarId? = garage.carOn(car, lastRead)

        fun withGuest(vin: Vin?) = copy(car = LinkedCar.Guest(vin), guestVins = guestVins + setOfNotNull(vin))

        fun hearing(vin: Reading<Vin>, garage: Garage): Record = when (vin) {
            is Reading.NotRead -> copy(car = car.hearing(vin))
            is Reading.Read if garage.carWith(vin.value) == null && (car is LinkedCar.Guest || vin.value in guestVins) -> withGuest(vin.value)
            is Reading.Read -> copy(car = LinkedCar.GaveVin(vin.value))
        }
    }
}
