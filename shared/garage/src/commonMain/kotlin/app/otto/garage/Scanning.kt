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
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class ScanProblem {
    NotAllowed,
    BluetoothOff,
    LocationOff,
    NoAdapterFound,
    CouldNotConnect,
    NotAnAdapter,
    AdapterSilent,
    NoCar,
    NewStandard,
    LinkLost,
    Paused,
}

sealed interface ScanState {
    data object Idle : ScanState
    data class Searching(val adapters: List<NearbyAdapter>, val target: CarId?) : ScanState
    data class ReadingCar(val adapter: NearbyAdapter, val target: CarId?) : ScanState
    data class Found(val car: CarId) : ScanState
    data class NewCar(val scan: Scan, val couldBe: List<SavedCar>) : ScanState {
        val vin: Vin? get() = (scan.reads.vin as? Reading.Read)?.value
    }
    data class Failed(val problem: ScanProblem, val target: CarId?) : ScanState
}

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
    private var running: Search? = null
    private val readsInFlight = MutableStateFlow(0)
    private val refreshesInFlight = MutableStateFlow(0)
    private val oneRead = Mutex()
    private var linked: LinkedCar = LinkedCar.Unknown
    private var guestCalls = 0
    private val refreshRead = MutableStateFlow(RefreshRead.OwnCar)
    private var offeredVin: Vin? = null

    val state: StateFlow<ScanState> = current.asStateFlow()

    val lastRefresh: StateFlow<RefreshRead> = refreshRead.asStateFlow()

    suspend fun search(target: CarId?, pick: (List<NearbyAdapter>) -> NearbyAdapter? = { null }): SearchEnd = coroutineScope {
        val search = Search(async(start = CoroutineStart.LAZY) { searchFor(target, pick) })
        val refused = turn.withLock {
            val reading = readsInFlight.value > 0
            if (!reading) {
                cut(SearchCut.NewSearch)
                running = search
            }
            reading
        }
        if (refused) {
            search.job.cancel()
            log("search refused: a read is running")
            return@coroutineScope SearchEnd.CutShort(SearchCut.Read)
        }
        try {
            search.job.await()
        } catch (cancelled: CancellationException) {
            ensureActive()
            SearchEnd.CutShort(checkNotNull(search.cutBy) { "a search was cancelled by nobody" })
        } finally {
            withContext(NonCancellable) { turn.withLock { if (running === search) running = null } }
        }
    }

    suspend fun read(adapter: NearbyAdapter, target: CarId?): ReadEnd = read(adapter, ScanUse.Own(target))

    suspend fun read(adapter: NearbyAdapter, use: ScanUse): ReadEnd = read(adapter, use, callCarMark())

    internal suspend fun callCarMark(): CallCarMark = turn.withLock { CallCarMark(guestCalls) }

    internal suspend fun read(adapter: NearbyAdapter, use: ScanUse, since: CallCarMark): ReadEnd {
        val mark = garage.eraseMark()
        turn.withLock {
            readsInFlight.value++
            cut(SearchCut.Read)
        }
        try {
            return oneRead.withLock { readUnlessNamePending(adapter, use, mark, since) }
        } finally {
            withContext(NonCancellable) { turn.withLock { readsInFlight.value-- } }
        }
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
        linked = LinkedCar.Unknown
        log("connect ${adapter.address} ${adapter.name}")
        val known = garage.load().adapters[adapter.address]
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
        linked.also { if (it == LinkedCar.Guest) linked = LinkedCar.Unknown }
    }

    private suspend fun filesOnOwnCar(use: ScanUse, since: CallCarMark): Boolean {
        if (use is ScanUse.Guest) return false
        val stillOwn = callCarMark() == since
        if (!stillOwn) log("read kept out of the garage: the call moved to a guest car while it ran")
        return stillOwn
    }

    suspend fun addCar(name: String) {
        val offer = current.value as? ScanState.NewCar ?: return
        val id = newId()
        garage.update { it.addScanned(id, name, offer.vin, offer.scan) }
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

    suspend fun refresh(adapter: NearbyAdapter): CarAnswered {
        val mark = garage.eraseMark()
        turn.withLock { refreshesInFlight.value++ }
        try {
            return refreshOpenLink(adapter, mark)
        } finally {
            withContext(NonCancellable) { turn.withLock { refreshesInFlight.value-- } }
        }
    }

    private suspend fun refreshOpenLink(adapter: NearbyAdapter, mark: EraseMark): CarAnswered =
        when (val connection = readOpenLink(adapter, refreshFrameWanted())) {
            is Connection.Failed -> CarAnswered.No.also { log("refresh failed: ${connection.problem}") }
            is Connection.Open -> when (val outcome = connection.value) {
                is ScanOutcome.Scanned -> CarAnswered.Yes.also { refreshed(adapter, outcome, mark) }
                else -> CarAnswered.No.also { log("refresh got ${outcome::class.simpleName}") }
            }
        }

    private suspend fun refreshed(adapter: NearbyAdapter, outcome: ScanOutcome.Scanned, mark: EraseMark) {
        val scan = Scan(now(), outcome.scan)
        val (filing, read) = garage.editUnlessErasedSince(mark) { before ->
            val (after, filing) = before.refreshFiling(scan, linked)
            val kept = if (filing == RefreshFiling.KeptOut) before else after.rememberAdapter(adapter.address, outcome.profile)
            kept to (filing to kept.refreshRead(scan, filing))
        } ?: return
        read?.let { refreshRead.value = it }
        when (filing) {
            RefreshFiling.KeptOut -> log("refresh dropped: the link reads a guest car, or the user picked another car")
            RefreshFiling.CodesNotRead -> log("refresh filed nothing: the stored codes were not read")
            RefreshFiling.NoCarTakesIt -> dropped(scan)
            is RefreshFiling.Filed -> {
                linked = LinkedCar.Own(filing.car)
                offeredVin = null
                logOdometerWithoutVin(scan, filing.car)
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
        cut(SearchCut.Dismissed)
        current.value = ScanState.Idle
    }

    suspend fun settle() {
        while (true) {
            readsInFlight.first { it == 0 }
            refreshesInFlight.first { it == 0 }
            val settled = turn.withLock {
                val idle = readsInFlight.value == 0 && refreshesInFlight.value == 0
                if (idle) {
                    cut(SearchCut.Dismissed)
                    current.value = ScanState.Idle
                }
                idle
            }
            if (settled) return
        }
    }

    private suspend fun searchFor(target: CarId?, pick: (List<NearbyAdapter>) -> NearbyAdapter?): SearchEnd {
        val me = currentCoroutineContext().job
        val readiness = radio.readiness()
        log("search for ${target?.value}: radio $readiness")
        readiness.problem()?.let { return searchFailed(me, it, target) }
        var seen = emptyList<NearbyAdapter>()
        var picked: NearbyAdapter? = null
        withTimeoutOrNull(SEARCH_TIME) {
            radio.sightings()
                .runningFold(emptyMap<String, NearbyAdapter>()) { known, sighting ->
                    val before = known[sighting.address]
                    if (before == null || (before.name == null && sighting.name != null)) log("seen ${sighting.address} ${sighting.name}")
                    known + (sighting.address to (sighting.takeIf { it.name != null } ?: before ?: sighting))
                }
                .transformWhile { known ->
                    seen = ranked(known.values)
                    writeIfRunning(me, ScanState.Searching(seen, target))
                    picked = pick(seen)
                    emit(Unit)
                    picked == null
                }
                .collect()
        }
        picked?.let {
            log("search picked ${it.address}")
            return SearchEnd.Picked(it)
        }
        log("search ended, found ${seen.size}")
        if (seen.isNotEmpty()) return SearchEnd.Seen(seen)
        return searchFailed(me, radio.readiness().problem() ?: ScanProblem.NoAdapterFound, target)
    }

    private suspend fun searchFailed(me: Job, problem: ScanProblem, target: CarId?): SearchEnd {
        log("failed: $problem")
        writeIfRunning(me, ScanState.Failed(problem, target))
        return SearchEnd.Failed(problem)
    }

    private suspend fun writeIfRunning(me: Job, next: ScanState) = turn.withLock {
        if (running?.job === me) current.value = next
    }

    private fun cut(by: SearchCut) {
        val search = running ?: return
        log("search cut short by $by")
        search.cutBy = by
        search.job.cancel()
        running = null
    }

    private class Search(val job: Deferred<SearchEnd>) {
        var cutBy: SearchCut? = null
    }

    private fun frameWantedFor(target: FilingTarget?) = FrameWanted { vin, stored -> garage.load().wantsFrame(vin, stored, target) }

    private fun refreshFrameWanted() = FrameWanted { vin, stored ->
        garage.load().let { it.wantsFrame(vin, stored, it.refreshTarget((vin as? Reading.Read)?.value, linked.own)) }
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
        if (received is Received.Saved) {
            linked = LinkedCar.Own(received.car)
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

    private fun ranked(adapters: Collection<NearbyAdapter>): List<NearbyAdapter> =
        adapters.sortedWith(compareByDescending<NearbyAdapter> { it.looksLikeAdapter() }.thenByDescending { it.name != null })

    private companion object {
        val SEARCH_TIME = 30.seconds
    }
}
