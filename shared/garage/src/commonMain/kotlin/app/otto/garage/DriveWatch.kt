package app.otto.garage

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

class DriveWatch(private val time: TimeSource.WithComparableMarks, private val recorder: DriveRecorder, private val log: DebugLog = DebugLog.Off) {
    private val raised = MutableSharedFlow<DriveAlert>(extraBufferCapacity = ALERTS_WAITING)
    private val carFoundAt = MutableStateFlow<ComparableTimeMark?>(null)
    private val hearing = Mutex()
    private val tripGoing = MutableStateFlow(false)
    private var trip: Trip? = null
    private var lastReadWithoutTrip: ComparableTimeMark? = null
    private var baselines = CodeBaselines()

    val alerts: SharedFlow<DriveAlert> = raised.asSharedFlow()

    val driving: StateFlow<Boolean> = tripGoing.asStateFlow()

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
                    val codeReads = launch { readCodesOfTheCar(ready, vinAsks) }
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

    private suspend fun countSilenceWhileDown() {
        repeatAfter { hear(DriveReading.NoAnswer)?.let(::nextReadAfter) }
    }

    private suspend fun repeatAfter(read: suspend () -> Duration?) {
        while (true) delay(read() ?: return)
    }

    private suspend fun readCodesOfTheCar(ready: ReadyAdapter, vinAsks: VinAsks) {
        repeatAfter {
            val asked = vinAsks.goOn
            val vinRead = asked && followCar(ready)
            val carAnswered = readCodes(ready)
            when {
                vinRead -> vinAsks.answered()
                asked && carAnswered -> vinAsks.unanswered()
            }
            WatchIntervals.CODES_EVERY
        }
    }

    private suspend fun followCar(ready: ReadyAdapter): Boolean {
        val vin = when (val read = ready.vin()) {
            is Reading.Read -> read.value
            is Reading.NotRead -> null.also { log("VIN not read for the drive, so the codes the car had stay as they were: $read") }
        }
        val car = hearing.withLock { baselines.follow(vin).also { if (it == CarRead.AnotherCar) closeTrip() } }
        if (car == CarRead.AnotherCar) log("the VIN is another car's, so the trip ends and the codes come from that car's own baseline")
        return vin != null
    }

    private suspend fun readCodes(ready: ReadyAdapter): Boolean {
        val at = time.markNow()
        val found = CodeRule.KINDS.mapNotNull { kind -> codesOf(ready, kind)?.let { kind to it } }.toMap()
        if (found.isEmpty()) return false
        hear(DriveReading.Codes(found), at)
        return true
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
            val current = tripGoingOn(at) ?: tripStartedBy(reading, at)
            if (current == null) {
                lastReadWithoutTrip = at
                return null
            }
            recorder.heard(reading, at)
            val alerts = current.hear(reading, at)
            current.silentFor(at) to alerts
        }
        alerts.forEach { raise(it) }
        return silentFor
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
        hearing.withLock { closeTrip() }
    }

    private suspend fun forgetCar() {
        log("another adapter holds the link, so the trip and the codes it knows start over")
        hearing.withLock {
            closeTrip()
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
