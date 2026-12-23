package app.otto.obd

import app.otto.model.Vin
import kotlin.time.TimeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface AdapterStart {
    data object AdapterSilent : AdapterStart
    data object LinkLost : AdapterStart
    data class Open(val adapter: ReadyAdapter) : AdapterStart
}

private sealed interface CarForAScan {
    data object NoCar : CarForAScan
    data object NewStandard : CarForAScan
    data class Found(val car: Car) : CarForAScan
}

class ReadyAdapter internal constructor(private val elm: Elm327, val profile: AdapterProfile) {
    private val finding = Mutex()
    private val scansWaiting = MutableStateFlow(0)
    private val scansRunning = MutableStateFlow(0)
    private var car: Car? = null

    val hung: Boolean get() = elm.hung

    suspend fun scan(asks: ScanAsks = ScanAsks()): ScanOutcome = try {
        scansRunning.update { it + 1 }
        when (val found = carForAScan()) {
            is CarForAScan.NoCar -> ScanOutcome.NoCar(profile)
            is CarForAScan.NewStandard -> ScanOutcome.NewStandard(profile)
            is CarForAScan.Found -> scanned(found.car.onItsProtocol().scan(asks))
        }
    } catch (_: LinkClosedException) {
        elm.log("link closed")
        ScanOutcome.LinkLost
    } finally {
        scansRunning.update { it - 1 }
    }

    private fun scanned(scan: CarScan): ScanOutcome {
        if (!scan.carAnsweredNothing) return ScanOutcome.Scanned(profile, scan)
        elm.log("the car answered no read in the scan")
        return ScanOutcome.NoCar(profile)
    }

    suspend fun supportedLive(): Reading<LiveSupport> = withCar { it.supportedLive() }

    suspend fun live(pid: LivePid): Reading<Double> = withCar { it.live(pid) }

    suspend fun codes(kind: CodeKind): Reading<List<DtcCode>> = withCar { it.onItsProtocol().behindScans().codes(kind) }

    suspend fun clearCodes(): ClearReply = when (val found = carAfterScans()) {
        is Reading.NotRead -> ClearReply.SpeedUnknown(found)
        is Reading.Read -> found.value.behindScans().clearCodes()
    }

    suspend fun freezeFrame(): Reading<FreezeFrame> = withCar { it.behindScans().freezeFrame() }

    suspend fun monitorTests(): Reading<MonitorTests> = withCar { it.onItsProtocol().behindScans().monitorTests() }

    suspend fun odometer(): Reading<CarOdometer> = withCar { it.behindScans().odometer() }

    suspend fun vin(): Reading<Vin> = withCar { it.behindScans().vin() }

    suspend fun nudge() = elm.sendUnloggedIfAnswered(ASK_IDENTITY, Elm327.AT_REPLY)

    private fun Car.behindScans(): Car = waitingBeforeEachRequest { scansRunning.first { it == 0 } }

    private suspend fun Car.onItsProtocol(): Car {
        if (protocol != null) return this
        return finding.withLock { car?.takeIf { it.protocol != null } ?: elm.carOnItsProtocol().also { car = it } }
    }

    private suspend fun <T> withCar(read: suspend (Car) -> Reading<T>): Reading<T> = when (val found = carAfterScans()) {
        is Reading.NotRead -> found
        is Reading.Read -> read(found.value)
    }

    private suspend fun carForAScan(): CarForAScan {
        scansWaiting.update { it + 1 }
        try {
            return finding.withLock {
                when (val found = car?.let { Reading.Read(it) } ?: remember(elm.findCar())) {
                    is Reading.Read -> CarForAScan.Found(found.value)
                    is Reading.NotRead -> if (elm.answersOnUds()) CarForAScan.NewStandard else CarForAScan.NoCar
                }
            }
        } finally {
            scansWaiting.update { it - 1 }
        }
    }

    private suspend fun carAfterScans(): Reading<Car> {
        while (true) {
            scansWaiting.first { it == 0 }
            finding.withLock {
                car?.let { return Reading.Read(it) }
                searchUntilAScanWaits()?.let { return remember(it) }
            }
        }
    }

    private suspend fun searchUntilAScanWaits(): Reading<Car>? = coroutineScope {
        val search = async { elm.findCar() }
        val scan = async { scansWaiting.first { it > 0 } }
        select {
            search.onAwait { found ->
                scan.cancel()
                found
            }
            scan.onAwait {
                elm.log("car search stopped for a scan")
                search.cancel()
                null
            }
        }
    }

    private fun remember(found: Reading<Car>): Reading<Car> = found.also { if (it is Reading.Read) car = it.value }

    suspend fun awaitClosed(): LinkEnd = elm.awaitClosed()
}

suspend fun <T> ByteLink.openAdapter(
    known: AdapterProfile? = null,
    log: DebugLog = DebugLog.Off,
    time: TimeSource = TimeSource.Monotonic,
    use: suspend (AdapterStart) -> T,
): T = elm327(log, time) {
    val start = try {
        setUp(known)?.let { AdapterStart.Open(ReadyAdapter(this, it)) } ?: AdapterStart.AdapterSilent
    } catch (_: LinkClosedException) {
        log("link closed")
        AdapterStart.LinkLost
    }
    use(start)
}

private suspend fun Car.scan(asks: ScanAsks): CarScan {
    val vin = vin()
    val listed = listed(CodeKind.Stored)
    val pending = codes(CodeKind.Pending)
    val permanent = codes(CodeKind.Permanent)
    val readiness = readiness()
    val stored = storedCodes(listed, readiness)
    val odometer = odometer()
    return CarScan(
        vin = vin,
        stored = stored,
        freezeFrame = if (stored is Reading.Read && stored.value.isNotEmpty() && asks.frame.wanted(vin, stored.value)) cappedFreezeFrame() else null,
        pending = pending,
        permanent = permanent,
        readiness = readiness,
        odometer = odometer,
        sinceCleared = if (asks.sinceCleared == SinceClearedAsk.Read) sinceCodesCleared() else null,
        outside = outsideAir(),
        kilometresCounted = if (odometer.sharesTheMileage()) null else kilometresCounted(),
        bmwEngine = if (bmwDmeReadable(vin, protocol)) bmwEngineFaults() else null,
    )
}
