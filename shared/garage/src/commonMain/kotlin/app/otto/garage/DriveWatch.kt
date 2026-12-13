package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlin.time.Duration
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class DriveWatch(private val log: DebugLog = DebugLog.Off) {
    private val raised = Channel<DriveAlert>(Channel.UNLIMITED)

    val alerts: Flow<DriveAlert> = raised.receiveAsFlow()

    suspend fun run(link: Flow<LinkState>, adapter: Flow<ReadyAdapter?>) {
        link.map { it.activeAdapter }.distinctUntilChanged().collectLatest { held ->
            if (held == null) return@collectLatest
            val codes = CodeAlerts()
            val limits = LimitAlerts()
            adapter.collectLatest { ready -> if (ready != null) watch(ready, codes, limits) }
        }
    }

    private suspend fun watch(ready: ReadyAdapter, codes: CodeAlerts, limits: LimitAlerts) {
        try {
            coroutineScope {
                launch { repeatAfter { readCodes(ready, codes) } }
                launch { repeatAfter { readLimits(ready, limits) } }
            }
        } catch (_: LinkClosedException) {
            log("link closed while watching the drive")
        }
    }

    private suspend fun repeatAfter(read: suspend () -> Duration) {
        while (true) delay(read())
    }

    private suspend fun readCodes(ready: ReadyAdapter, codes: CodeAlerts): Duration {
        val read = mutableMapOf<CodeKind, List<DtcCode>>()
        for (kind in CodeAlerts.WATCHED) {
            when (val reading = ready.codes(kind)) {
                is Reading.Read -> read[kind] = reading.value
                is Reading.NotRead -> {
                    log("$kind codes not read for the drive: $reading")
                    return WatchIntervals.SILENT_CAR_EVERY
                }
            }
        }
        codes.hear(read)?.let(::raise)
        return WatchIntervals.CODES_EVERY
    }

    private suspend fun readLimits(ready: ReadyAdapter, limits: LimitAlerts): Duration {
        var silent = false
        for (limit in LiveLimit.entries) {
            when (val reading = ready.live(limit.pid)) {
                is Reading.Read -> limits.hear(limit, reading.value)?.let(::raise)
                is Reading.NotRead -> {
                    log("$limit not read for the drive: $reading")
                    silent = true
                }
            }
        }
        return if (silent) WatchIntervals.SILENT_CAR_EVERY else WatchIntervals.LIMITS_EVERY
    }

    private fun raise(alert: DriveAlert) {
        log("alert: $alert")
        raised.trySend(alert)
    }

    private fun log(message: String) = log.write(LogTopic.Live, message)
}
