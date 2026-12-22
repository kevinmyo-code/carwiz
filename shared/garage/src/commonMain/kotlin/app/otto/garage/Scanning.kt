package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.AdapterProfile
import app.otto.obd.DebugLog
import app.otto.obd.FrameWanted
import app.otto.obd.LogTopic
import app.otto.obd.Reading
import app.otto.obd.ScanAsks
import app.otto.obd.ScanOutcome
import kotlin.time.Instant
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class Scanning(
    private val radio: AdapterRadio,
    private val garage: SavedGarage,
    private val now: () -> Instant,
    private val newId: () -> CarId,
    private val read: suspend (NearbyAdapter, AdapterProfile?, ScanAsks) -> Connection<ScanOutcome>,
    private val readOpenLink: suspend (NearbyAdapter, FrameWanted) -> Connection<ScanOutcome>,
    private val decodeVin: suspend (Vin) -> VinDecode,
    private val log: DebugLog = DebugLog.Off,
) {
    private val current = MutableStateFlow<ScanState>(ScanState.Idle)
    private val turn = Mutex()
    private val searches = AdapterSearch(radio, turn, current, log)
    private val readsInFlight = MutableStateFlow(0)
    private val refreshesInFlight = MutableStateFlow(0)
    private val oneRead = Mutex()
    private val onLink = MutableStateFlow<LinkedCar>(LinkedCar.Unknown)
    private var linked: LinkedCar by onLink::value
    private var guestCalls = 0
    private val refreshRead = MutableStateFlow(RefreshRead.OwnCar)
    private var offeredVin: Vin? = null

    val state: StateFlow<ScanState> = current.asStateFlow()

    val lastRefresh: StateFlow<RefreshRead> = refreshRead.asStateFlow()

    internal val linkedCar: StateFlow<LinkedCar> = onLink.asStateFlow()

    internal suspend fun restore(car: LinkedCar) {
        onLink.compareAndSet(LinkedCar.Unknown, car.unlessItGivesItsVin(garage.load()))
    }

    suspend fun search(target: CarId?, pick: (List<NearbyAdapter>) -> NearbyAdapter? = { null }): SearchEnd =
        searches.search(target, readRunning = { readsInFlight.value > 0 }, pick)

    suspend fun read(adapter: NearbyAdapter, target: CarId?): ReadEnd = read(adapter, ScanUse.Own(target))

    suspend fun read(adapter: NearbyAdapter, use: ScanUse): ReadEnd = read(adapter, use, callCarMark())

    internal suspend fun callCarMark(): CallCarMark = turn.withLock { CallCarMark(guestCalls) }

    internal suspend fun read(adapter: NearbyAdapter, use: ScanUse, since: CallCarMark): ReadEnd {
        val mark = garage.eraseMark()
        turn.withLock {
            readsInFlight.value++
            searches.cut(SearchCut.Read)
        }
        try {
            return oneRead.withLock { readUnlessNamePending(adapter, use, mark, since) }
        } finally {
            withContext(NonCancellable) { turn.withLock { readEnded() } }
        }
    }

    private fun readEnded() {
        readsInFlight.value--
        if (readsInFlight.value == 0 && current.value is ScanState.ReadingCar) current.value = ScanState.Idle
    }

    private suspend fun readUnlessNamePending(adapter: NearbyAdapter, use: ScanUse, mark: EraseMark, since: CallCarMark): ReadEnd {
        val target = use.target
        val pending = turn.withLock {
            (current.value as? ScanState.NewCar).also { if (it == null) current.value = ScanState.ReadingCar(adapter, target) }
        }
        if (pending != null && use is ScanUse.Guest) return notMine() ?: readUnlessNamePending(adapter, use, mark, since)
        if (pending != null) {
            log("read of ${adapter.address} skipped: a scan waits for the user to name its car")
            return ReadEnd.Unfiled(pending.scan)
        }
        val saved = garage.load()
        turn.withLock { if (CallCarMark(guestCalls) == since) linked = linked.whenReading(use, saved) }
        log("connect ${adapter.address} ${adapter.name}")
        val known = saved.adapters[adapter.address]
        val outcome = when (val connection = read(adapter, known, ScanAsks(frameWantedFor(target?.let(FilingTarget::UserPicked)), use.sinceCleared))) {
            is Connection.Failed -> return fail(connection.problem, target)
            is Connection.Open -> connection.value
        }
        val end = when (outcome) {
            ScanOutcome.AdapterSilent -> fail(ScanProblem.AdapterSilent, target)
            is ScanOutcome.NoCar -> fail(if (remembered(adapter, outcome.profile, mark)) ScanProblem.NoCar else ScanProblem.LinkLost, target)
            is ScanOutcome.NewStandard -> fail(if (remembered(adapter, outcome.profile, mark)) ScanProblem.NewStandard else ScanProblem.LinkLost, target)
            ScanOutcome.LinkLost -> fail(ScanProblem.LinkLost, target)
            is ScanOutcome.Scanned ->
                if (filesOnOwnCar(use, since)) file(Scan(now(), outcome.scan), target, mark) { it.rememberAdapter(adapter.address, outcome.profile) }
                else look(Scan(now(), outcome.scan), mark) { it.rememberAdapter(adapter.address, outcome.profile) }
        }
        log("scan ended: ${current.value::class.simpleName}")
        return end
    }

    suspend fun callOnGuest() = turn.withLock {
        guestCalls++
        linked = LinkedCar.Guest
        log("the call moved to a guest car, so the link reads a guest car")
    }

    internal fun linkedOwnCar(): CarId? = linked.own

    internal suspend fun callOnOwnCar(): LinkedCar = turn.withLock {
        linked.also { if (it == LinkedCar.Guest) linked = LinkedCar.Unclaimed }
    }

    private suspend fun filesOnOwnCar(use: ScanUse, since: CallCarMark): Boolean {
        if (use is ScanUse.Guest) return false
        val stillOwn = callCarMark() == since
        if (!stillOwn) log("read kept out of the garage: the call moved to a guest car while it ran")
        return stillOwn
    }

    suspend fun addCar(name: String) {
        val offer = current.value as? ScanState.NewCar ?: return
        val id = garage.edit { before ->
            when (val received = before.receive(offer.scan, target = null)) {
                is Received.Saved -> received.garage to received.car
                is Received.UnknownCar -> newId().let { before.addScanned(it, name.ifBlank { UNNAMED_CAR }, offer.vin, offer.scan) to it }
            }
        }
        log("added car ${id.value}")
        linked = LinkedCar.Own(id)
        refreshRead.value = RefreshRead.OwnCar
        current.value = ScanState.Found(id)
    }

    suspend fun claim(car: CarId) {
        val offer = current.value as? ScanState.NewCar ?: return
        log("claimed by car ${car.value}")
        file(offer.scan, car)
    }

    suspend fun notMine(): ReadEnd.Looked? {
        val offer = turn.withLock { (current.value as? ScanState.NewCar)?.also { current.value = ScanState.Idle } } ?: return null
        linked = LinkedCar.Guest
        garage.update(Garage::selectAnotherCar)
        log("new car offer kept out of the garage for a guest call")
        return looked(offer.scan)
    }

    private suspend fun look(scan: Scan, mark: EraseMark, prepare: (Garage) -> Garage): ReadEnd {
        val vin = (scan.reads.vin as? Reading.Read)?.value
        if (vin != null && garage.load().carWith(vin) != null) {
            log("guest read: vin=read, and it is a garage car's")
            return file(scan, null, mark, prepare)
        }
        current.value = ScanState.Idle
        linked = LinkedCar.Guest
        return looked(scan)
    }

    private suspend fun looked(scan: Scan): ReadEnd.Looked {
        val vin = (scan.reads.vin as? Reading.Read)?.value
        log("guest read: vin=${if (vin == null) "not_read" else "read"}, nothing saved")
        return ReadEnd.Looked(scan, vin?.let { decodeVin(it) })
    }

    suspend fun refresh(adapter: NearbyAdapter): CarAnswered =
        if (refresh(adapter, RefreshAsk.Timer) == ScanNow.NoAnswer) CarAnswered.No else CarAnswered.Yes

    internal suspend fun scanNow(adapter: NearbyAdapter): ScanNow = refresh(adapter, RefreshAsk.User)

    private suspend fun refresh(adapter: NearbyAdapter, ask: RefreshAsk): ScanNow {
        val mark = garage.eraseMark()
        turn.withLock { refreshesInFlight.value++ }
        try {
            return refreshOpenLink(adapter, mark, ask)
        } finally {
            withContext(NonCancellable) { turn.withLock { refreshesInFlight.value-- } }
        }
    }

    private suspend fun refreshOpenLink(adapter: NearbyAdapter, mark: EraseMark, ask: RefreshAsk): ScanNow =
        when (val connection = readOpenLink(adapter, refreshFrameWanted())) {
            is Connection.Failed -> ScanNow.NoAnswer.also { log("refresh failed: ${connection.problem}") }
            is Connection.Open -> when (val outcome = connection.value) {
                is ScanOutcome.Scanned -> refreshed(adapter, outcome, mark, ask)
                else -> ScanNow.NoAnswer.also { log("refresh got ${outcome::class.simpleName}") }
            }
        }

    private suspend fun refreshed(adapter: NearbyAdapter, outcome: ScanOutcome.Scanned, mark: EraseMark, ask: RefreshAsk): ScanNow {
        val scan = Scan(now(), outcome.scan)
        val (filing, read) = garage.editUnlessErasedSince(mark) { before ->
            val (after, filing) = before.refreshFiling(scan, linked, ask)
            val kept = if (filing == RefreshFiling.KeptOut) before else after.rememberAdapter(adapter.address, outcome.profile)
            kept to (filing to kept.refreshRead(scan, filing))
        } ?: return ScanNow.NotFiled
        read?.let { refreshRead.value = it }
        return when (filing) {
            RefreshFiling.KeptOut -> ScanNow.NotFiled.also { log("refresh dropped: the link reads a guest car, or the user picked another car") }
            RefreshFiling.CodesNotRead -> ScanNow.CodesNotRead.also { log("refresh filed nothing: the stored codes were not read") }
            RefreshFiling.NoCarTakesIt -> {
                dropped(scan)
                if (scan.reads.vin is Reading.Read) ScanNow.NotFiled else ScanNow.VinNotRead
            }
            is RefreshFiling.Filed -> {
                linked = LinkedCar.Own(filing.car)
                offeredVin = null
                logOdometerWithoutVin(scan, filing.car)
                ScanNow.Filed(filing.car)
            }
        }
    }

    private suspend fun dropped(scan: Scan) {
        val vin = (scan.reads.vin as? Reading.Read)?.value
        if (vin == null || vin == offeredVin) return log("refresh dropped: no garage car takes it")
        val couldBe = (garage.load().receive(scan, null) as? Received.UnknownCar)?.couldBe.orEmpty()
        val offered = turn.withLock {
            val free = readsInFlight.value == 0 && current.value.let { it is ScanState.Idle || it is ScanState.Found || it is ScanState.Failed }
            if (free) current.value = ScanState.NewCar(scan, couldBe)
            free
        }
        if (offered) offeredVin = vin
        log(if (offered) "refresh offered as a new car: its VIN matches no car" else "refresh dropped while a scan is under way: its VIN matches no car")
    }

    suspend fun readFromCar(read: OdometerFromCar) {
        val owner = garage.edit { before ->
            val after = before.readOdometerFromCar(read, now())
            after to before.carWith(read.vin)?.id?.takeIf { after != before }
        }
        log(owner?.let { "odometer from the car filed for car ${it.value}" } ?: "odometer from the car not saved: no car has its VIN, or the reading is implausible")
    }

    suspend fun dismiss() = turn.withLock {
        if (readsInFlight.value > 0) return@withLock
        searches.cut(SearchCut.Dismissed)
        current.value = ScanState.Idle
    }

    suspend fun settle() {
        while (true) {
            readsInFlight.first { it == 0 }
            refreshesInFlight.first { it == 0 }
            val settled = turn.withLock {
                val idle = readsInFlight.value == 0 && refreshesInFlight.value == 0
                if (idle) {
                    searches.cut(SearchCut.Dismissed)
                    current.value = ScanState.Idle
                }
                idle
            }
            if (settled) return
        }
    }

    private fun frameWantedFor(target: FilingTarget?) = FrameWanted { vin, stored -> garage.load().wantsFrame(vin, stored, target) }

    private fun refreshFrameWanted() = FrameWanted { vin, stored ->
        val read = (vin as? Reading.Read)?.value
        garage.load().let { it.wantsFrame(vin, stored, it.refreshTarget(read, it.carOnLink(linked, read))) }
    }

    private suspend fun remembered(adapter: NearbyAdapter, profile: AdapterProfile, mark: EraseMark): Boolean =
        garage.editUnlessErasedSince(mark) { it.rememberAdapter(adapter.address, profile) to Unit } != null

    private suspend fun file(scan: Scan, target: CarId?, mark: EraseMark = garage.eraseMark(), prepare: (Garage) -> Garage = { it }): ReadEnd {
        val received = garage.editUnlessErasedSince(mark) { before ->
            val garage = prepare(before)
            when (val result = garage.receive(scan, target?.let(FilingTarget::UserPicked))) {
                is Received.Saved -> result.garage to result
                is Received.UnknownCar -> garage to result
            }
        } ?: return fail(ScanProblem.LinkLost, target)
        linked = when (received) {
            is Received.Saved -> LinkedCar.Own(received.car)
            is Received.UnknownCar -> LinkedCar.Unclaimed
        }
        if (received is Received.Saved) {
            refreshRead.value = RefreshRead.OwnCar
            logOdometerWithoutVin(scan, received.car)
        }
        current.value = when (received) {
            is Received.Saved -> ScanState.Found(received.car)
            is Received.UnknownCar -> ScanState.NewCar(received.scan, received.couldBe)
        }
        return when (received) {
            is Received.Saved -> ReadEnd.Filed(received.car, scan)
            is Received.UnknownCar -> ReadEnd.Unfiled(scan)
        }
    }

    private fun logOdometerWithoutVin(scan: Scan, car: CarId?) {
        if (scan.odometerWithoutVin()) log("odometer from the scan not saved for car ${car?.value}: the VIN was not read")
    }

    private fun log(message: String) = log.write(LogTopic.Scan, message)

    private fun fail(problem: ScanProblem, target: CarId?): ReadEnd {
        log("failed: $problem")
        current.value = ScanState.Failed(problem, target)
        return ReadEnd.Failed(problem)
    }


}
