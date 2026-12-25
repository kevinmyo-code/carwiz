package app.otto.garage

import app.otto.model.Vin
import app.otto.obd.CodeKind
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import app.otto.obd.LinkClosedException
import app.otto.obd.LivePid
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DriveWatch(
    private val time: TimeSource.WithComparableMarks,
    private val recorder: DriveRecorder,
    private val onAdapter: CarOnAdapter,
    private val log: DebugLog = DebugLog.Off,
) {
    private val raised = MutableSharedFlow<DriveAlert>(extraBufferCapacity = ALERTS_WAITING)
    private val carFoundAt = MutableStateFlow<ComparableTimeMark?>(null)
    private val hearing = Mutex()
    private val tripGoing = MutableStateFlow(false)
    private val engineHeat = MutableStateFlow<EngineHeat>(EngineHeat.NotRead)
    private var trip: Trip? = null
    private var lastReadWithoutTrip: ComparableTimeMark? = null
    private var baselines = CodeBaselines()

    val alerts: SharedFlow<DriveAlert> = raised.asSharedFlow()

    val driving: StateFlow<Boolean> = tripGoing.asStateFlow()

    val heat: StateFlow<EngineHeat> = engineHeat.asStateFlow()

    fun carFound() {
        carFoundAt.value = time.markNow()
    }

    suspend fun run(link: Flow<LinkState>, adapter: Flow<ReadyAdapter?>) {
        var heldAddress: String? = null
        combine(link, adapter) { state, ready -> state.activeAdapter?.address to watchingFor(state, ready) }.distinctUntilChanged().collectLatest { (address, watching) ->
            val previous = heldAddress
            if (address != null) heldAddress = address
            if (address != null && previous != null && address != previous) forgetCar()
            when (watching) {
                is Watching.Car -> readWhileDriving(watching.ready)
                Watching.LinkDown -> countSilenceWhileDown()
                Watching.Waiting -> Unit
                Watching.Released -> endTrip()
            }
        }
    }

    private suspend fun readWhileDriving(ready: ReadyAdapter) {
        val vinAsks = VinAsks()
        try {
            while (true) {
                val readsBegan = time.markNow()
                coroutineScope {
                    val carHeard = CompletableDeferred<Unit>()
                    if (!goesOnInAnUnheardCar()) carHeard.complete(Unit)
                    val codeReads = launch { readCodesOfTheCar(ready, vinAsks, carHeard) }
                    carHeard.await()
                    readLive(ready)
                    codeReads.cancel()
                }
                val parkedAt = maxOf(hearing.withLock { lastReadWithoutTrip } ?: readsBegan, readsBegan)
                log("the car is parked, so the drive reads wait for a refresh or a reconnect to find it")
                carFoundAt.first { found -> found != null && found > parkedAt }
            }
        } catch (_: LinkClosedException) {
            log("link closed while watching the drive")
        }
    }

    private suspend fun goesOnInAnUnheardCar(): Boolean =
        onAdapter.heardCar() == null && hearing.withLock { trip?.isOver(time.markNow()) == false }

    private suspend fun countSilenceWhileDown() {
        repeatAfter { hear(DriveReading.NoAnswer)?.let(::nextReadAfter) }
    }

    private suspend fun repeatAfter(read: suspend () -> Duration?) {
        while (true) delay(read() ?: return)
    }

    private suspend fun readCodesOfTheCar(ready: ReadyAdapter, vinAsks: VinAsks, carHeard: CompletableDeferred<Unit>) {
        repeatAfter {
            val vin = if (vinAsks.goOn) ready.vin() else null
            val at = time.markNow()
            val codes = CodeRule.KINDS.mapNotNull { kind -> codesOf(ready, kind)?.let { kind to it } }.toMap()
            if (vin != null) vinAnswered(vin, carAnswers = codes.isNotEmpty(), vinAsks)
            if (!carHeard.isCompleted && vin !is Reading.Read && codes.isEmpty()) hear(DriveReading.NoAnswer)?.let { silentFor -> return@repeatAfter nextReadAfter(silentFor) }
            carHeard.complete(Unit)
            if (codes.isNotEmpty()) hear(DriveReading.Codes(codes), at)
            WatchIntervals.CODES_EVERY
        }
    }

    private fun vinAnswered(vin: Reading<Vin>, carAnswers: Boolean, vinAsks: VinAsks) {
        if (vin is Reading.NotRead) log("VIN not read for the drive: $vin")
        when {
            vin is Reading.Read -> vinAsks.answered()
            carAnswers -> vinAsks.unanswered()
        }
        if (vin is Reading.Read || carAnswers) onAdapter.answered(vin)
    }

    private suspend fun codesOf(ready: ReadyAdapter, kind: CodeKind): List<DtcCode>? = when (val reading = ready.codes(kind)) {
        is Reading.Read -> reading.value
        is Reading.NotRead -> null.also { log("$kind codes not read for the drive: $reading") }
    }

    private suspend fun readLive(ready: ReadyAdapter) {
        val pids = watchedBy(ready) ?: return
        if (pids.isEmpty()) return log("the car supports none of the values the drive watches")
        repeatAfter { sweep(ready, pids) }
    }

    private suspend fun watchedBy(ready: ReadyAdapter): Set<LivePid>? {
        while (true) {
            val at = time.markNow()
            when (val found = ready.supportedLive()) {
                is Reading.Read -> return DriveRecorder.RECORDED intersect found.value.pids
                is Reading.NotRead -> {
                    log("car did not say which values it supports for the drive: $found")
                    delay(nextReadAfter(hear(DriveReading.NoAnswer, at) ?: return null))
                }
            }
        }
    }

    private suspend fun sweep(ready: ReadyAdapter, pids: Set<LivePid>): Duration? {
        val at = time.markNow()
        val values = pids.mapNotNull { pid -> (ready.live(pid) as? Reading.Read<Double>)?.let { pid to it.value } }.toMap()
        if (values.isEmpty()) log("the car answered none of ${pids.size} values for the drive")
        val silentFor = hear(if (values.isEmpty()) DriveReading.NoAnswer else DriveReading.Live(values), at)
        return silentFor?.let(::nextReadAfter)
    }

    private fun nextReadAfter(silentFor: Duration): Duration =
        if (silentFor < DriveLimits.SILENT_FOR) WatchIntervals.LIVE_EVERY else WatchIntervals.SILENT_CAR_EVERY

    private suspend fun hear(reading: DriveReading, at: ComparableTimeMark = time.markNow()): Duration? {
        val (silentFor, alerts) = hearing.withLock {
            followCar()
            val current = tripGoingOn(at) ?: tripStartedBy(reading, at)
            if (current == null) {
                lastReadWithoutTrip = at
                return null
            }
            recorder.heard(reading, at)
            engineHeat.value = engineHeat.value.after(reading)
            val alerts = current.hear(reading, at)
            current.silentFor(at) to alerts
        }
        alerts.forEach { raise(it) }
        return silentFor
    }

    private suspend fun followCar() {
        val heard = onAdapter.heardCar() ?: return
        if (baselines.follow(heard) == CarRead.SameCar) return
        log("the adapter is in another car, so the trip ends and the codes come from that car's own baseline")
        closeTrip()
        engineHeat.value = EngineHeat.NotRead
    }

    private suspend fun tripGoingOn(at: ComparableTimeMark): Trip? {
        val current = trip ?: return null
        if (!current.isOver(at)) return current
        log("the trip ended after ${DriveLimits.PARKED_AFTER_SILENT_FOR} without an answer from the car")
        closeTrip()
        return null
    }

    private suspend fun tripStartedBy(reading: DriveReading, at: ComparableTimeMark): Trip? {
        if (reading == DriveReading.NoAnswer) return null
        log("a trip started")
        val codes = baselines.current
        codes.newTrip()
        tripGoing.value = true
        recorder.started(at)
        return Trip(at, codes).also { trip = it }
    }

    private suspend fun closeTrip() {
        if (trip == null) return
        trip = null
        tripGoing.value = false
        recorder.ended()
    }

    private suspend fun endTrip() {
        hearing.withLock {
            closeTrip()
            engineHeat.value = EngineHeat.NotRead
        }
    }

    private suspend fun forgetCar() {
        log("another adapter holds the link, so the trip and the codes it knows start over")
        hearing.withLock {
            closeTrip()
            engineHeat.value = EngineHeat.NotRead
            baselines = CodeBaselines()
        }
    }

    private suspend fun raise(alert: DriveAlert) {
        log("alert: $alert")
        raised.emit(alert)
    }

    private fun log(message: String) = log.write(LogTopic.Live, message)

    private companion object {
        const val ALERTS_WAITING = 16
    }
}

private sealed interface Watching {
    data class Car(val ready: ReadyAdapter) : Watching

    data object LinkDown : Watching

    data object Waiting : Watching

    data object Released : Watching
}

private fun watchingFor(state: LinkState, ready: ReadyAdapter?): Watching = when {
    ready != null -> Watching.Car(ready)
    state is LinkState.Reconnecting -> Watching.LinkDown
    state.activeAdapter == null -> Watching.Released
    else -> Watching.Waiting
}
