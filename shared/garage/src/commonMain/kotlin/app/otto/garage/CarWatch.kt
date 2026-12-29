package app.otto.garage

import app.otto.model.CarId
import app.otto.model.LiveFreshness
import app.otto.model.Units
import app.otto.model.Vin
import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CarWatch(
    private val scope: CoroutineScope,
    radio: AdapterRadio,
    private val garage: SavedGarage,
    hold: SavedHold,
    foreground: Flow<Boolean>,
    appShown: Flow<Boolean>,
    callUp: Flow<Boolean>,
    now: () -> Instant,
    private val time: TimeSource.WithComparableMarks,
    newId: () -> CarId,
    decoder: VinDecoder,
    drives: DriveBook,
    private val log: DebugLog = DebugLog.Off,
    suspendsOffScreen: Boolean = false,
) {
    private val onAdapter = CarOnAdapter(garage, ::forgetCallReads)

    val drops = LinkDrops(now)

    private val link = AdapterLink(
        radio,
        time,
        drops,
        log,
        allowed = combine(foreground, callUp) { shown, calling -> shown || calling },
        uses = listOf(appShown, callUp).map { it.stateIn(scope, SharingStarted.Eagerly, false) },
        outlivesBluetoothOff = suspendsOffScreen,
        standbys = ::standbysFor,
        onOpen = onAdapter::linkOpened,
        onDrop = onAdapter::linkDropped,
    )
    private val holdRead = CompletableDeferred<Unit>()
    private val keepAwake = KeepAwake(time, needed = appShown.map { !it }, pulses = suspendsOffScreen, log)
    private val recorder = LiveRecorder(time, log)
    private val holds = ScreenHolds()
    private val liveShown = MutableStateFlow(false)

    val scanning = Scanning(radio, garage, now, newId, link::scan, link::scanOpenLink, decoder::decode, log, link::sighted, onAdapter)

    private val drive = DriveWatch(
        time,
        DriveRecorder(drives, onAdapter, { garage.load().car(it) != null }, now, { drive -> garage.update { it.drove(drive) } }, log),
        onAdapter,
        log,
    )

    val guided = GuidedConnect(scope, scanning, link.state, garage, time)

    val state: StateFlow<LinkState> = link.state

    val held: Flow<NearbyAdapter?> = link.held

    val adaptersToReach: Flow<List<NearbyAdapter>> = onceTheHoldIsRead(
        combine(link.held, link.state, onAdapter.dongles, link.steppedInFor, drive.driving) { held, state, dongles, steppedInFor, driving ->
            val others = held?.let(dongles::standingInFor).orEmpty()
            listOfNotNull(held) + if (state.letsAnotherStandIn) others else others.filter { !driving && it.isSameAs(steppedInFor) }
        }.distinctUntilChanged(),
    )

    val adaptersKept: Flow<List<NearbyAdapter>> = onceTheHoldIsRead(
        combine(link.stateWithoutFalseIdle.filterNot { it is LinkState.Lost }, onAdapter.dongles) { state, dongles ->
            state.heldAdapter?.let { listOf(it) + dongles.standingInFor(it) }.orEmpty()
        }.distinctUntilChanged(),
    )

    val stateOnceRestored: Flow<LinkState> = onceTheHoldIsRead(link.stateWithoutFalseIdle)

    val live: StateFlow<CallLive> = recorder.state

    @OptIn(ExperimentalCoroutinesApi::class)
    fun liveBoard(units: Units): Flow<LiveBoard> = combine(live, onAdapter.places, ::Pair).transformLatest { (samples, place) ->
        emit(LiveBoard.of(samples, time.markNow(), units, place))
        delay(LiveFreshness.lasts(samples.sweepTook) + LiveRecorder.SAMPLE_EVERY)
        emit(LiveBoard.of(samples, time.markNow(), units, place))
    }

    val reads = CallReads(time, log)

    val alerts: SharedFlow<DriveAlert> = drive.alerts

    val heat: StateFlow<EngineHeat> = drive.heat

    val hotCar: Flow<HotCar?> = combine(drive.heat, drive.driving) { heat, driving ->
        if (heat is EngineHeat.Hot && driving) carOnAdapter()?.let { HotCar(it.id, heat.celsius) } else null
    }.distinctUntilChanged()

    val keepsPhoneAwake: StateFlow<Boolean> = combine(drive.driving, keepAwake.awake) { driving, waiting -> driving || waiting }.stateIn(scope, SharingStarted.Eagerly, false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val maybeDriving: StateFlow<Boolean> = combine(drive.driving, link.state, appShown) { driving, state, shown -> Triple(driving, state.carReach, shown) }
        .distinctUntilChanged()
        .transformLatest { (driving, reach) ->
            emit(driving || reach != CarReach.Away)
            val settlesWithin = reach.settlesWithin
            if (driving || settlesWithin == null) return@transformLatest
            delay(settlesWithin)
            emit(false)
        }
        .stateIn(scope, SharingStarted.Eagerly, false)

    private val odometer = CallOdometer(scanning::readFromCar, log)

    val clearing = CodeClearer(link.ready, garage, onAdapter, now, refresh = { scanNow(it) }, log)

    init {
        scope.launch { link.run() }
        scope.launch { keepFresh(link.state, keepAwake.awake, hearsUnreadCar(), ::refresh) }
        scope.launch { keepHeld(hold) }
        scope.launch { keepAwake.run(link.ready) }
        scope.launch { recorder.run(combine(callUp, holds.isHeld(ScreenRead.LiveValues)) { calling, held -> calling || held }, link.ready) }
        scope.launch { reads.run(combine(callUp, holds.isHeld(ScreenRead.MonitorTests), ::testsWantedBy), link.ready) }
        scope.launch { odometer.run(callUp, link.ready) }
        scope.launch { DriveHandovers(garage, drives, log).run() }
        scope.launch { WaitingReadsFiling(garage, drives, onAdapter, log).run() }
        scope.launch { drive.run(link.state, link.ready) }
        scope.launch { callUp.collect { up -> if (!up) onAdapter.callOnOwnCar() } }
        scope.launch { onAdapter.places.collect { if (it == AdapterPlace.NotReadYet) forgetCallReads() } }
    }

    private suspend fun keepHeld(hold: SavedHold) {
        hold.readLink()?.let { saved ->
            onAdapter.restore(saved)
            saved.adapter?.let { link.restore(it, garage.load().adapters[it.address]) }
        }
        holdRead.complete(Unit)
        combine(link.held, onAdapter.dongles, ::Pair).collectLatest { (adapter, dongles) ->
            while (!hold.tryWrite(adapter, dongles.carOf(adapter), dongles.filterNot { it.isOf(adapter) })) delay(WatchIntervals.REFRESH_EVERY)
        }
    }

    private fun <T> onceTheHoldIsRead(values: Flow<T>): Flow<T> = flow {
        holdRead.await()
        emitAll(values)
    }

    private fun hearsUnreadCar(): Flow<Boolean> =
        combine(live, onAdapter.isUnread) { samples, unread -> unread && samples.status is LiveStatus.Sampling }.distinctUntilChanged()

    private suspend fun refresh(adapter: NearbyAdapter): CarAnswered = scanning.refresh(adapter).also { if (it == CarAnswered.Yes) carFound() }

    private fun carFound() {
        drive.carFound()
        keepAwake.carAnswered()
    }

    suspend fun callOnGuest() {
        onAdapter.callOnGuest()
        log.write(LogTopic.Scan, "the call moved to a guest car, so only a scan with a garage car's VIN is saved")
        guided.forgetOwnRead()
        forgetCallReads()
    }

    suspend fun callOnOwnCar() {
        forgetCallReads()
        onAdapter.callOnOwnCar()
    }

    fun isInGuest(vin: Vin?): Boolean = onAdapter.isInGuest(vin)

    fun confirmInGuest(): Boolean = onAdapter.confirmInGuest()

    fun adapterPlace(): AdapterPlace = onAdapter.place()

    fun carOnAdapter(): SavedCar? = when (val place = adapterPlace()) {
        is AdapterPlace.GarageCar -> place.car
        AdapterPlace.PickedCar, AdapterPlace.CarWithoutVin -> garage.garage.value?.takeUnless(onAdapter::mayBeInAnotherCar)?.let { saved -> saved.ownCar?.let(saved::car) }
        AdapterPlace.NotReadYet, AdapterPlace.NewCar, AdapterPlace.GuestCar, is AdapterPlace.UnknownCar -> null
    }

    val otherGarageCar: Flow<SavedCar?> = onAdapter.places.map { (it as? AdapterPlace.GarageCar)?.car }.distinctUntilChanged()

    val otherCar: Flow<OtherCar?> = onAdapter.places.filterNot { it == AdapterPlace.NotReadYet }.map(AdapterPlace::otherCar).distinctUntilChanged()

    fun placesFor(car: CarId): Flow<AdapterPlace> = onAdapter.placesFor(car)

    suspend fun scanNow(car: CarId): ScanNow {
        val adapter = link.state.value.takeUnless { it is LinkState.Paused }?.heldAdapter ?: return ScanNow.NoAdapter
        return scanning.scanNow(adapter, car).also { if (it.carAnswered) carFound() }
    }

    fun codesPage(car: CarId, screen: CoroutineScope): CodesPage = CodesPage(car, screen, app = scope, ::scanNow, clearing)

    fun showLive(shown: Boolean) {
        if (liveShown.getAndUpdate { shown } == shown) return
        if (shown) holds.take(LIVE_PAGE) else holds.release(LIVE_PAGE)
    }

    suspend fun readFor(what: Set<ScreenRead>): Nothing = holds.holdOpen(what)

    fun forgetCallReads() {
        reads.forget()
        recorder.forget()
    }

    suspend fun use(adapter: NearbyAdapter) {
        scanning.dismiss()
        link.use(adapter, garage.load().adapters[adapter.address])
        val settled = withTimeoutOrNull(FIRST_READ_WITHIN) { link.state.first { it.connectedTo(adapter) || it is LinkState.Lost || it is LinkState.Asleep } }
        if (settled?.connectedTo(adapter) == true) refresh(adapter)
    }

    private fun LinkState.connectedTo(adapter: NearbyAdapter) = this is LinkState.Connected && this.adapter.address == adapter.address

    fun disconnect() {
        link.state.value.heldAdapter?.let(onAdapter::putAway)
        link.release()
    }

    fun adapterNearby(address: String) {
        val state = link.state.value
        val mayTakeOver = state.letsAnotherStandIn || !drive.driving.value && address.equals(link.steppedInFor.value?.address, ignoreCase = true)
        val standby = if (mayTakeOver) standbysFor(state.heldAdapter).firstOrNull { it.adapter.address.equals(address, ignoreCase = true) } else null
        if (standby == null) link.nearby(address) else link.standIn(standby)
    }

    private fun standbysFor(held: NearbyAdapter?): List<StandbyAdapter> =
        onAdapter.donglesNow.standingInFor(held).map { StandbyAdapter(it, garage.garage.value?.adapters?.get(it.address)) }

    suspend fun letGo() {
        link.release()
        val settled = withTimeoutOrNull(LET_GO_WITHIN) {
            link.state.first { it == LinkState.Idle }
            scanning.settle()
        }
        checkNotNull(settled) { "the adapter link and the scans did not stop within $LET_GO_WITHIN" }
        onAdapter.forget()
        drops.forget()
    }

    private fun testsWantedBy(calling: Boolean, held: Boolean): ReadsFor = when {
        calling -> ReadsFor.Call
        held -> ReadsFor.Screen
        else -> ReadsFor.Nobody
    }

    private companion object {
        val LET_GO_WITHIN = 10.seconds
        val FIRST_READ_WITHIN = 1.minutes
        val LIVE_PAGE = setOf(ScreenRead.LiveValues)
    }
}
