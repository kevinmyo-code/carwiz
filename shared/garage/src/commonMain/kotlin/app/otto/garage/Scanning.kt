package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.obd.AdapterProfile
import app.otto.obd.CarScan
import app.otto.obd.DebugLog
import app.otto.obd.FrameWanted
import app.otto.obd.LogTopic
import app.otto.obd.Reading
import app.otto.obd.ScanAsks
import app.otto.obd.ScanOutcome
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class Scanning(
    private val radio: AdapterRadio,
    private val garage: SavedGarage,
    private val now: () -> Instant,
    private val newId: () -> CarId,
    private val read: suspend (NearbyAdapter, AdapterProfile?, ScanAsks) -> Connection<ScanOutcome>,
    private val readOpenLink: suspend (NearbyAdapter, FrameWanted) -> Connection<ScanOutcome>,
    private val decodeVin: suspend (Vin) -> VinDecode,
    private val log: DebugLog = DebugLog.Off,
    sighted: (String) -> Unit = {},
    internal val onAdapter: CarOnAdapter = CarOnAdapter(garage),
) {
    private val current = MutableStateFlow<ScanState>(ScanState.Idle)
    private val turn = Mutex()
    private val searches = AdapterSearch(radio, turn, current, sighted, log)
    private val readsInFlight = MutableStateFlow(0)
    private val refreshesInFlight = MutableStateFlow(0)
    private val oneRead = Mutex()
    private var offered: Offered? = null

    val state: StateFlow<ScanState> = current.asStateFlow()

    suspend fun search(target: CarId?, pick: (List<NearbyAdapter>) -> NearbyAdapter? = { null }): SearchEnd =
        searches.search(target, readRunning = { readsInFlight.value > 0 }, pick)

    suspend fun read(adapter: NearbyAdapter, target: CarId?): ReadEnd = read(adapter, ScanUse.Own(target))

    suspend fun read(adapter: NearbyAdapter, use: ScanUse): ReadEnd = read(adapter, use, onAdapter.callMark)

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
        var leftBehind: ScanState.NewCar? = null
        val pending = turn.withLock {
            leftBehind = current.value as? ScanState.NewCar
            (current.value as? ScanState.NewCar)?.takeIf(onAdapter::isStillIn).also { if (it == null) current.value = ScanState.ReadingCar(adapter, target) }
        }
        if (pending == null && leftBehind != null) offered = null
        if (pending != null && use is ScanUse.Guest) return notMine() ?: readUnlessNamePending(adapter, use, mark, since)
        if (pending != null) {
            log("read of ${adapter.address} skipped: a scan waits for the user to name its car")
            return ReadEnd.Unfiled(pending.scan)
        }
        val saved = garage.load()
        onAdapter.reading(use, since)
        log("connect ${adapter.address} ${adapter.name}")
        val known = saved.adapters[adapter.address]
        val end = when (val connection = read(adapter, known, ScanAsks(frameWantedFor(use), use.sinceCleared))) {
            is Connection.Failed -> fail(connection.problem, target)
            is Connection.Open -> when (val outcome = connection.value) {
                ScanOutcome.AdapterSilent -> fail(ScanProblem.AdapterSilent, target)
                is ScanOutcome.NoCar -> fail(if (remembered(adapter, outcome.profile, mark)) ScanProblem.NoCar else ScanProblem.LinkLost, target)
                is ScanOutcome.NewStandard -> fail(if (remembered(adapter, outcome.profile, mark)) ScanProblem.NewStandard else ScanProblem.LinkLost, target)
                ScanOutcome.LinkLost -> fail(ScanProblem.LinkLost, target)
                is ScanOutcome.Scanned -> scanned(outcome, use, mark, since) { it.rememberAdapter(adapter.address, outcome.profile) }
            }
        }
        if (end is ReadEnd.Failed) {
            onAdapter.reading(use, since)
            leftBehind?.let { current.value = it }
        }
        log("scan ended: ${current.value::class.simpleName}")
        return end
    }

    private suspend fun scanned(outcome: ScanOutcome.Scanned, use: ScanUse, mark: EraseMark, since: CallCarMark, prepare: (Garage) -> Garage): ReadEnd {
        val scan = heard(outcome.scan, looksUp = use !is ScanUse.Guest)
        val target = onAdapter.targetOf(use, outcome.scan.vin).takeIf { scan.vin == null }
        return if (filesOnOwnCar(use, since)) file(scan, target, mark, prepare = prepare) else look(scan, mark, prepare)
    }

    private suspend fun heard(reads: CarScan, looksUp: Boolean = true): Scan {
        if (looksUp && !onAdapter.isCallOnGuest) (reads.vin as? Reading.Read)?.let { lookUpIfNew(it.value) }
        onAdapter.answered(reads.vin)
        return Scan(now(), reads).withVinGivenBy(onAdapter.linked)
    }

    private suspend fun lookUpIfNew(vin: Vin) {
        val saved = garage.load()
        if (saved.carWith(vin) != null || onAdapter.decodeOf(vin) is VinDecode.Decoded) return
        val decode = saved.cars.firstOrNull { it.vin == vin }?.decode
            ?: withTimeoutOrNull(LOOK_UP_WITHIN) { decodeVin(vin) }
            ?: VinDecode.Failed(LookupProblem.Unreachable)
        onAdapter.lookedUp(vin, decode)
        log("looked up the VIN of a car that is not in the garage: ${if (decode is VinDecode.Decoded) "Decoded" else decode}")
    }

    private suspend fun offer(scan: Scan, couldBe: List<SavedCar>): ScanState.NewCar {
        val decode = scan.vin?.let(onAdapter::decodeOf)
        val picked = garage.load().ownCar
        val (clashing, open) = couldBe.partition { it.clashesWith(decode) }
        val clashes = clashing.firstOrNull { it.vin == scan.vin } ?: clashing.firstOrNull { it.id == picked }
        val likely = if (scan.vin == null) garage.load().onlyCarWithNoVin() else open.onlyOneLike(decode?.details)
        return ScanState.NewCar(scan, open.sortedBy { it != likely } + listOfNotNull(clashes), decode?.details, likely, clashes, onAdapter.visit)
    }

    private fun filesOnOwnCar(use: ScanUse, since: CallCarMark): Boolean {
        if (use is ScanUse.Guest) return false
        val stillOwn = onAdapter.callMark == since
        if (!stillOwn) log("read kept out of the garage: the call moved to a guest car while it ran")
        return stillOwn
    }

    suspend fun addCar(name: String?): CarId? {
        val offer = current.value as? ScanState.NewCar ?: return null
        val id = garage.edit { before ->
            when (val received = before.receive(offer.scan, target = null)) {
                is Received.Saved -> received.garage to received.car
                is Received.UnknownCar -> newId().let { before.addScanned(it, givenNameOrUnnamed(name), offer.vin, offer.scan) to it }
            }.let { (after, car) -> after.correcting(guessesOf(offer), offer.vin) to car }
        }
        log("added car ${id.value}")
        nameUnlessMoved(offer, id)
        current.value = ScanState.Found(id)
        return id
    }

    suspend fun claim(car: CarId): ReadEnd? {
        val offer = current.value as? ScanState.NewCar ?: return null
        log("claimed by car ${car.value}")
        return file(offer.scan, car, offer = offer, prepare = { before ->
            before.fixMistypedVin(car, offer.vin).changeCar(car) { claimed -> offer.read?.let(claimed::trusting) ?: claimed }
        })
    }

    private fun nameUnlessMoved(offer: ScanState.NewCar, car: CarId) {
        if (onAdapter.isStillIn(offer)) onAdapter.named(car) else log("the adapter left the car of this offer, so the open link keeps its own car")
    }

    private fun guessesOf(offer: ScanState.NewCar): List<VinGuess> = if (onAdapter.isStillIn(offer)) onAdapter.guesses else emptyList()

    suspend fun notMine(): ReadEnd.Looked? {
        val offer = turn.withLock { (current.value as? ScanState.NewCar)?.also { current.value = ScanState.Idle } } ?: return null
        if (onAdapter.isStillIn(offer)) onAdapter.readAsGuest(offer.vin)
        garage.update(Garage::selectAnotherCar)
        log("new car offer kept out of the garage for a guest call")
        return looked(offer.scan)
    }

    private suspend fun look(scan: Scan, mark: EraseMark, prepare: (Garage) -> Garage): ReadEnd {
        if (garage.load().ownsVinOf(scan)) {
            log("guest read: vin=read, and it is a garage car's")
            return file(scan, null, mark, prepare = prepare)
        }
        current.value = ScanState.Idle
        onAdapter.readAsGuest(scan.vin)
        return looked(scan)
    }

    private suspend fun looked(scan: Scan): ReadEnd.Looked {
        log("guest read: vin=${if (scan.vin == null) "not_read" else "read"}, nothing saved")
        return ReadEnd.Looked(scan, scan.vin?.let { decodeVin(it) })
    }

    suspend fun refresh(adapter: NearbyAdapter): CarAnswered =
        if (refresh(adapter, RefreshAsk.Timer).carAnswered) CarAnswered.Yes else CarAnswered.No

    internal suspend fun scanNow(adapter: NearbyAdapter, car: CarId): ScanNow = refresh(adapter, RefreshAsk.User(car))

    private suspend fun refresh(adapter: NearbyAdapter, ask: RefreshAsk): ScanNow {
        val mark = garage.eraseMark()
        turn.withLock { refreshesInFlight.value++ }
        try {
            return readAndFile(adapter, mark, ask)
        } finally {
            withContext(NonCancellable) { turn.withLock { refreshesInFlight.value-- } }
        }
    }

    private suspend fun readFor(ask: RefreshAsk, adapter: NearbyAdapter): Connection<ScanOutcome> = when (ask) {
        RefreshAsk.Timer -> readOpenLink(adapter, refreshFrameWanted())
        is RefreshAsk.User -> read(adapter, garage.load().adapters[adapter.address], ScanAsks(refreshFrameWanted()))
    }

    private suspend fun readAndFile(adapter: NearbyAdapter, mark: EraseMark, ask: RefreshAsk): ScanNow =
        when (val connection = readFor(ask, adapter)) {
            is Connection.Failed -> ScanNow.NoAdapter.also { log("refresh failed: ${connection.problem}") }
            is Connection.Open -> {
                if (ask is RefreshAsk.User) onAdapter.scannedFor(ask.car)
                when (val outcome = connection.value) {
                    is ScanOutcome.Scanned -> refreshed(adapter, outcome, mark, ask)
                    else -> ScanNow.NoAnswer.also { log("refresh got ${outcome::class.simpleName}") }
                }
            }
        }

    private suspend fun refreshed(adapter: NearbyAdapter, outcome: ScanOutcome.Scanned, mark: EraseMark, ask: RefreshAsk): ScanNow {
        val scan = heard(outcome.scan)
        val filing = garage.editUnlessErasedSince(mark) { before ->
            val (after, filing) = before.refreshFiling(scan, onAdapter, ask)
            (if (filing == RefreshFiling.KeptOut) before else after.correcting(onAdapter.guesses, scan.vin).rememberAdapter(adapter.address, outcome.profile)) to filing
        } ?: return ScanNow.NotFiled
        return when (filing) {
            RefreshFiling.KeptOut -> ScanNow.NotFiled.also { log("refresh dropped: the link reads a guest car, or the user picked another car") }
            RefreshFiling.CodesNotRead -> ScanNow.CodesNotRead.also { log("refresh filed nothing: the stored codes were not read") }
            RefreshFiling.NoCarTakesIt -> {
                dropped(scan, ask)
                if (scan.vin == null) ScanNow.VinNotRead else ScanNow.NotFiled
            }
            is RefreshFiling.Filed -> {
                onAdapter.filed(filing.car)
                onAdapter.guessed(filing.car, scan)
                onAdapter.corrected(scan.vin)
                offered = null
                if (scan.vin != null) withdrawOfferWithoutVin()
                logOdometerWithoutVin(scan, filing.car)
                ScanNow.Filed(filing.car)
            }
        }
    }

    private suspend fun withdrawOfferWithoutVin() = turn.withLock {
        val offer = current.value as? ScanState.NewCar ?: return@withLock
        if (offer.vin == null && onAdapter.isStillIn(offer)) current.value = ScanState.Idle
    }

    private suspend fun dropped(scan: Scan, ask: RefreshAsk) {
        val vin = scan.vin
        val offersAgain = ask is RefreshAsk.User
        val offering = Offered(vin, onAdapter.visit.takeIf { vin == null })
        val asks = if (vin == null) !offersAgain && onAdapter.isInNoKnownCar() else true
        if (!asks || offering == offered && !offersAgain) return log("refresh dropped: no garage car takes it")
        val couldBe = (garage.load().receive(scan, null) as? Received.UnknownCar)?.couldBe.orEmpty()
        val offer = offer(scan, couldBe)
        val shown = turn.withLock {
            val free = readsInFlight.value == 0 && current.value.givesWayTo(offer)
            if (free) current.value = offer
            free
        }
        if (shown) offered = offering
        log(if (shown) "refresh offered as a new car: no car takes it" else "refresh dropped while a scan is under way: no car takes it")
    }

    private fun ScanState.givesWayTo(offer: ScanState.NewCar): Boolean = when (this) {
        ScanState.Idle, is ScanState.Found, is ScanState.Failed -> true
        is ScanState.NewCar -> if (visit == offer.visit) vin == null && offer.vin != null else vin == null || vin != offer.vin
        is ScanState.Searching, is ScanState.Seen, is ScanState.ReadingCar -> false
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

    private fun frameWantedFor(use: ScanUse) = FrameWanted { vin, stored ->
        garage.load().wantsFrame(vin, stored, onAdapter.targetOf(use, vin)?.let(FilingTarget::UserPicked))
    }

    private fun refreshFrameWanted() = FrameWanted { vin, stored ->
        garage.load().let { it.wantsFrame(vin, stored, onAdapter.garageCarGiving(vin)?.let(FilingTarget::OnAdapter)) }
    }

    private suspend fun remembered(adapter: NearbyAdapter, profile: AdapterProfile, mark: EraseMark): Boolean =
        garage.editUnlessErasedSince(mark) { it.rememberAdapter(adapter.address, profile) to Unit } != null

    private suspend fun file(scan: Scan, target: CarId?, mark: EraseMark = garage.eraseMark(), offer: ScanState.NewCar? = null, prepare: (Garage) -> Garage = { it }): ReadEnd {
        val guesses = if (offer == null) onAdapter.guesses else guessesOf(offer)
        val received = garage.editUnlessErasedSince(mark) { before ->
            val garage = prepare(before)
            when (val result = garage.receive(scan, target?.let(FilingTarget::UserPicked))) {
                is Received.Saved -> result.garage.correcting(guesses, scan.vin) to result
                is Received.UnknownCar -> garage to result
            }
        } ?: return fail(ScanProblem.LinkLost, target)
        when (received) {
            is Received.Saved -> if (offer == null) onAdapter.named(received.car) else nameUnlessMoved(offer, received.car)
            is Received.UnknownCar -> onAdapter.unclaimed()
        }
        if (received is Received.Saved) {
            if (offer == null || onAdapter.isStillIn(offer)) onAdapter.guessed(received.car, scan)
            onAdapter.corrected(scan.vin)
            logOdometerWithoutVin(scan, received.car)
        }
        current.value = when (received) {
            is Received.Saved -> ScanState.Found(received.car)
            is Received.UnknownCar -> offer(received.scan, received.couldBe)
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

    private data class Offered(val vin: Vin?, val visit: Int?)

    private companion object {
        val LOOK_UP_WITHIN = 6.seconds
    }
}
