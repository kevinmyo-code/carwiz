package app.otto.obd

import kotlin.time.TimeSource

suspend fun ByteLink.oneScan(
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
