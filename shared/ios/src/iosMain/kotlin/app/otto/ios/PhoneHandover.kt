package app.otto.ios

import app.otto.garage.CarHandovers
import app.otto.garage.CarToTake
import app.otto.garage.Giving
import app.otto.garage.HandoverDesk
import app.otto.garage.SavedGarage
import app.otto.garage.SendState
import app.otto.garage.Taking
import app.otto.model.CarId
import app.otto.model.Units
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class PhoneHandover internal constructor(handovers: CarHandovers, private val saved: SavedGarage, private val units: () -> Units, private val scope: CoroutineScope) {
    private val desk = HandoverDesk(handovers, scope)

    fun watchGiving(onChange: (GivingView?) -> Unit): CallWatch = CallWatch(scope.launch { desk.giving.collect { onChange(it?.let(::givingView)) } })

    fun watchTaking(onChange: (TakingView?) -> Unit): CallWatch = CallWatch(scope.launch { desk.taking.collect { onChange(it?.let(::takingView)) } })

    fun look(car: String) = desk.look(CarId(car))

    fun send(car: String) = desk.send(CarId(car))

    fun cancel(car: String) = desk.cancel(CarId(car))

    fun opened(url: String): Boolean = desk.opened(url)

    fun openAgain() = desk.openAgain()

    fun add() = desk.add()

    fun close() = desk.close()

    private fun takingView(taking: Taking): TakingView = when (taking) {
        Taking.Opening -> TakeOpeningView
        is Taking.Offered -> TakeOfferedView(offeredCarView(taking.offered), taking.adding, taking.failed)
        is Taking.Ended -> TakeEndedView(taking.why.name)
        is Taking.Added -> TakeAddedView(taking.car.value)
    }

    private fun offeredCarView(offered: CarToTake): OfferedCarView = with(offered.car) {
        OfferedCarView(
            name = name,
            vin = vin?.value,
            odometer = odometers.lastRead?.let { odometerView(it, units()) },
            scans = scans.firstOrNull()?.let { SavedScansView(scans.size, epochSeconds(it.at)) },
            entries = maintenance.entries.size,
            sentSeconds = epochSeconds(offered.sentAt),
            sellerAppConfirmed = offered.sellerAppConfirmed,
            joins = offered.joins?.let { saved.garage.value?.car(it)?.name },
        )
    }
}

class GivingView internal constructor(val car: String, val state: GiveStateView?, val busy: Boolean, val failed: String?)

sealed class GiveStateView

class GiveWaitingView internal constructor(val address: String, val untilSeconds: Double) : GiveStateView()

object GiveTakenView : GiveStateView()

object GiveReceivedView : GiveStateView()

object GiveNotSentView : GiveStateView()

sealed class TakingView

object TakeOpeningView : TakingView()

class TakeOfferedView internal constructor(val car: OfferedCarView, val adding: Boolean, val failed: Boolean) : TakingView()

class TakeEndedView internal constructor(val why: String) : TakingView()

class TakeAddedView internal constructor(val car: String) : TakingView()

class OfferedCarView internal constructor(
    val name: String,
    val vin: String?,
    val odometer: SharedOdometerView?,
    val scans: SavedScansView?,
    val entries: Int,
    val sentSeconds: Double,
    val sellerAppConfirmed: Boolean,
    val joins: String?,
)

private fun givingView(giving: Giving) = GivingView(
    giving.car.value,
    when (val state = giving.state) {
        is SendState.Waiting -> GiveWaitingView(state.address, epochSeconds(state.until))
        SendState.Taken -> GiveTakenView
        SendState.Received -> GiveReceivedView
        SendState.NotSent, is SendState.Refused -> GiveNotSentView
        null -> null
    },
    giving.busy,
    giving.failed?.name,
)
