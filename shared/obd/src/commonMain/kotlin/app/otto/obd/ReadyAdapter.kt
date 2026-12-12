package app.otto.obd

import kotlin.time.TimeSource

sealed interface AdapterStart {
    data object AdapterSilent : AdapterStart
    data object LinkLost : AdapterStart
    data class Open(val adapter: ReadyAdapter) : AdapterStart
}

class ReadyAdapter internal constructor(private val elm: Elm327, val profile: AdapterProfile) {
    private var car: Car? = null

    suspend fun scan(): ScanOutcome = try {
        when (val found = car?.let { Reading.Read(it) } ?: elm.findCar()) {
            is Reading.NotRead -> if (elm.answersOnUds()) ScanOutcome.NewStandard(profile) else ScanOutcome.NoCar(profile)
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

private suspend fun Car.scan() = CarScan(
    vin = vin(),
    stored = codes(CodeKind.Stored),
    pending = codes(CodeKind.Pending),
    permanent = codes(CodeKind.Permanent),
    readiness = readiness(),
)
