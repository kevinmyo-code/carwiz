package app.otto.obd

import kotlin.time.TimeSource

sealed interface SessionStart {
    data object AdapterSilent : SessionStart
    data object LinkLost : SessionStart
    data class Open(val session: AdapterSession) : SessionStart
}

class AdapterSession internal constructor(private val elm: Elm327, val profile: AdapterProfile) {
    private var car: Car? = null

    suspend fun scan(): ScanOutcome = try {
        when (val found = car?.let { Reading.Read(it) } ?: elm.findCar()) {
            is Reading.NotRead -> ScanOutcome.NoCar(profile)
            is Reading.Read -> {
                car = found.value
                ScanOutcome.Scanned(profile, found.value.scan())
            }
        }
    } catch (_: LinkClosedException) {
        elm.log("link closed")
        ScanOutcome.LinkLost
    }

    suspend fun awaitClosed() = elm.closed.join()
}

suspend fun <T> ByteLink.openSession(
    known: AdapterProfile? = null,
    log: DebugLog = DebugLog.Off,
    time: TimeSource = TimeSource.Monotonic,
    use: suspend (SessionStart) -> T,
): T = elm327(log, time) {
    val start = try {
        setUp(known)?.let { SessionStart.Open(AdapterSession(this, it)) } ?: SessionStart.AdapterSilent
    } catch (_: LinkClosedException) {
        log("link closed")
        SessionStart.LinkLost
    }
    use(start)
}

suspend fun ByteLink.scanCar(
    known: AdapterProfile? = null,
    log: DebugLog = DebugLog.Off,
    time: TimeSource = TimeSource.Monotonic,
): ScanOutcome = openSession(known, log, time) { start ->
    when (start) {
        SessionStart.AdapterSilent -> ScanOutcome.AdapterSilent
        SessionStart.LinkLost -> ScanOutcome.LinkLost
        is SessionStart.Open -> start.session.scan()
    }
}

private suspend fun Car.scan() = CarScan(
    vin = vin(),
    stored = codes(CodeKind.Stored),
    pending = codes(CodeKind.Pending),
    permanent = codes(CodeKind.Permanent),
    readiness = readiness(),
)
