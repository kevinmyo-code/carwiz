package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.SinceClearedAsk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update

internal data class CallCarMark(val guestCalls: Int)

class CarOnAdapter(private val garage: SavedGarage) {
    private val record = MutableStateFlow(Record())
    private val saved: Garage get() = garage.garage.value ?: Garage()

    internal val linked: LinkedCar get() = record.value.car

    internal val lastRead: Flow<LastRead> =
        combine(record, garage.garage) { now, saved -> (saved ?: Garage()).lastReadBy(now.car) }.distinctUntilChanged()

    internal val callMark: CallCarMark get() = record.value.mark

    internal val isGuests: Boolean get() = record.value.let { it.callOnGuest || it.car is LinkedCar.Guest }

    internal fun ownCar(): CarId? = (saved.lastReadBy(linked) as? LastRead.Own)?.car

    internal suspend fun restore(lastRead: LastRead) {
        val remembered = LinkedCar.NotNamed(lastRead.unlessItGivesItsVin(garage.load()))
        record.update { if (it.car == LinkedCar.NotNamed()) it.copy(car = remembered) else it }
    }

    internal fun linkOpened() = change { if (callOnGuest) LinkedCar.Guest(vin = null) else LinkedCar.NotNamed(saved.lastReadBy(car)) }

    internal fun linkDropped() = change { LinkedCar.NotNamed(saved.lastReadBy(car)) }

    internal fun reading(use: ScanUse, since: CallCarMark) =
        change { car.whenReading(if (mark == since) use else ScanUse.Guest(SinceClearedAsk.Skip), saved) }

    internal fun answered(vin: Vin?) {
        if (vin == null) return
        record.update {
            val guests = saved.carWith(vin) == null && (it.car is LinkedCar.Guest || vin in it.guestVins)
            if (guests) it.withGuest(vin) else it.copy(car = LinkedCar.GaveVin(vin))
        }
    }

    internal fun readAsGuest(vin: Vin?) = record.update { it.withGuest(vin ?: it.car.givenVin) }

    internal fun named(own: CarId) = change { car as? LinkedCar.GaveVin ?: LinkedCar.Picked(own) }

    internal fun filedWithNoVin(on: CarId) = change { if (car is LinkedCar.NotNamed) LinkedCar.NotNamed(LastRead.Own(on)) else car }

    internal fun unclaimed() = change { if (car is LinkedCar.NotNamed) LinkedCar.NotNamed(LastRead.Unclaimed) else car }

    internal fun callOnGuest() = record.update { it.copy(callOnGuest = true, mark = CallCarMark(it.mark.guestCalls + 1)) }

    internal fun callOnOwnCar() = record.update { it.copy(callOnGuest = false) }

    internal fun forget() = record.update { Record(mark = it.mark) }

    private fun change(next: Record.() -> LinkedCar) = record.update { it.copy(car = it.next()) }

    private data class Record(
        val car: LinkedCar = LinkedCar.NotNamed(),
        val guestVins: Set<Vin> = emptySet(),
        val callOnGuest: Boolean = false,
        val mark: CallCarMark = CallCarMark(0),
    ) {
        fun withGuest(vin: Vin?) = copy(car = LinkedCar.Guest(vin), guestVins = guestVins + setOfNotNull(vin))
    }
}
