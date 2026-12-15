package app.otto.garage

import app.otto.obd.CodeKind
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import app.otto.obd.LinkClosedException
import app.otto.obd.LivePid
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DriveWatch(private val time: TimeSource.WithComparableMarks, private val log: DebugLog = DebugLog.Off) {
    private val raised = MutableSharedFlow<DriveAlert>(extraBufferCapacity = ALERTS_WAITING)
    private val hearing = Mutex()

    val alerts: SharedFlow<DriveAlert> = raised.asSharedFlow()

    suspend fun run(link: Flow<LinkState>, adapter: Flow<ReadyAdapter?>) {
        link.map { it.activeAdapter }.distinctUntilChanged().collectLatest { held ->
            if (held == null) return@collectLatest
            val rules = DriveRules()
            coroutineScope {
                launch { link.filterIsInstance<LinkState.Reconnecting>().collect { hear(rules, DriveReading.NoAnswer) } }
                adapter.collectLatest { ready -> if (ready != null) watch(ready, rules) }
            }
        }
    }

    private suspend fun watch(ready: ReadyAdapter, rules: DriveRules) {
        try {
            coroutineScope {
                launch { repeatAfter { readCodes(ready, rules) } }
                launch { readLive(ready, rules) }
            }
        } catch (_: LinkClosedException) {
            log("link closed while watching the drive")
        }
    }

    private suspend fun repeatAfter(read: suspend () -> Duration) {
        while (true) delay(read())
    }

    private suspend fun readCodes(ready: ReadyAdapter, rules: DriveRules): Duration {
        val found = mutableMapOf<CodeKind, List<DtcCode>>()
        for (kind in CodeRule.KINDS) {
            when (val reading = ready.codes(kind)) {
                is Reading.Read -> found[kind] = reading.value
                is Reading.NotRead -> {
                    log("$kind codes not read for the drive: $reading")
                    return WatchIntervals.SILENT_CAR_EVERY
                }
            }
        }
        hear(rules, DriveReading.Codes(found))
        return WatchIntervals.CODES_EVERY
    }

    private suspend fun readLive(ready: ReadyAdapter, rules: DriveRules) {
        val pids = watchedBy(ready, rules)
        if (pids.isEmpty()) return log("the car supports none of the values the drive watches")
        repeatAfter { sweep(ready, rules, pids) }
    }

    private suspend fun watchedBy(ready: ReadyAdapter, rules: DriveRules): Set<LivePid> {
        while (true) {
            when (val found = ready.supportedLive()) {
                is Reading.Read -> return DriveRules.WATCHED intersect found.value.pids
                is Reading.NotRead -> {
                    log("car did not say which values it supports for the drive: $found")
                    hear(rules, DriveReading.NoAnswer)
                    delay(WatchIntervals.SILENT_CAR_EVERY)
                }
            }
        }
    }

    private suspend fun sweep(ready: ReadyAdapter, rules: DriveRules, pids: Set<LivePid>): Duration {
        val values = pids.mapNotNull { pid -> (ready.live(pid) as? Reading.Read<Double>)?.let { pid to it.value } }.toMap()
        if (values.isEmpty()) {
            log("the car answered none of ${pids.size} values for the drive")
            hear(rules, DriveReading.NoAnswer)
            return WatchIntervals.SILENT_CAR_EVERY
        }
        hear(rules, DriveReading.Live(values))
        return WatchIntervals.LIVE_EVERY
    }

    private suspend fun hear(rules: DriveRules, reading: DriveReading) {
        hearing.withLock { rules.hear(reading, time.markNow()) }.forEach { raise(it) }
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
