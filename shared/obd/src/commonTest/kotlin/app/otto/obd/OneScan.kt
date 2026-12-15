package app.otto.obd

import kotlin.time.TimeSource

suspend fun ByteLink.oneScan(
    known: AdapterProfile? = null,
    log: DebugLog = DebugLog.Off,
    time: TimeSource = TimeSource.Monotonic,
    frameWanted: FrameWanted = FrameWanted.Always,
): ScanOutcome = openAdapter(known, log, time) { start ->
    when (start) {
        AdapterStart.AdapterSilent -> ScanOutcome.AdapterSilent
        AdapterStart.LinkLost -> ScanOutcome.LinkLost
        is AdapterStart.Open -> start.adapter.scan(ScanAsks(frameWanted))
    }
}
