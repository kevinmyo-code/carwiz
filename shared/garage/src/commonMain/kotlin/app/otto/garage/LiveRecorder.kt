package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import app.otto.obd.LivePid
import app.otto.obd.LiveSupport
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update

class LiveRecorder(private val time: TimeSource.WithComparableMarks, private val log: DebugLog = DebugLog.Off) {
    private val current = MutableStateFlow(CallLive.Off)

    val state: StateFlow<CallLive> = current.asStateFlow()

    suspend fun run(wanted: Flow<Boolean>, adapter: Flow<ReadyAdapter?>) {
        wanted.distinctUntilChanged().collectLatest { on ->
            current.value = if (on) CallLive(LiveStatus.NoAdapter, emptyMap()) else CallLive.Off
            if (on) adapter.collectLatest { ready -> if (ready == null) status(LiveStatus.NoAdapter) else record(ready) }
        }
    }

    fun forget() {
        log("live samples forgotten: they are from another car")
        current.update { it.copy(samples = emptyMap()) }
    }

    private suspend fun record(ready: ReadyAdapter) {
        try {
            val support = supported(ready)
            if (support.pids.isEmpty()) nothingSupported() else sample(ready, support)
        } catch (_: LinkClosedException) {
            log("link closed while recording")
            status(LiveStatus.NoAdapter)
        }
    }

    private suspend fun supported(ready: ReadyAdapter): LiveSupport {
        status(LiveStatus.Asking)
        while (true) {
            when (val found = ready.supportedLive()) {
                is Reading.Read -> return found.value
                is Reading.NotRead -> {
                    log("car did not say which values it supports: $found, asking again in $ASK_AGAIN_AFTER")
                    status(LiveStatus.CarSilent(found))
                    delay(ASK_AGAIN_AFTER)
                }
            }
        }
    }

    private suspend fun sample(ready: ReadyAdapter, support: LiveSupport) {
        val supported = support.pids
        log("sampling ${supported.size} values: ${supported.joinToString()}, oxygen sensors ${support.oxygenSensors}")
        current.update { it.copy(status = LiveStatus.Sampling(supported), oxygenSensors = support.oxygenSensors) }
        while (true) {
            val started = time.markNow()
            val sweep = supported.associateWith { pid -> LiveSample(time.markNow(), ready.live(pid)) }
            val took = started.elapsedNow()
            log("sweep read ${sweep.values.count { it.reading is Reading.Read }} of ${sweep.size} in ${took.inWholeMilliseconds} ms")
            current.update { it.copy(status = statusAfter(sweep), samples = it.samples.with(sweep, time.markNow() - KEEP_FOR), sweepTook = took) }
            delay(SAMPLE_EVERY - took)
        }
    }

    private fun statusAfter(sweep: Map<LivePid, LiveSample>): LiveStatus {
        val notRead = sweep.values.mapNotNull { it.reading as? Reading.NotRead }
        return if (notRead.size == sweep.size) LiveStatus.CarSilent(notRead.first()) else LiveStatus.Sampling(sweep.keys)
    }

    private fun nothingSupported() {
        log("the car supports none of the live values")
        status(LiveStatus.NothingSupported)
    }

    private fun status(next: LiveStatus) = current.update { it.copy(status = next) }

    private fun log(message: String) = log.write(LogTopic.Live, message)

    companion object {
        val SAMPLE_EVERY = 1.seconds
        val KEEP_FOR = 5.minutes
        val ASK_AGAIN_AFTER = 10.seconds
    }
}

private fun Map<LivePid, List<LiveSample>>.with(sweep: Map<LivePid, LiveSample>, oldest: ComparableTimeMark): Map<LivePid, List<LiveSample>> =
    (keys + sweep.keys).associateWith { pid ->
        (getOrElse(pid) { emptyList() } + listOfNotNull(sweep[pid])).dropWhile { it.at < oldest }
    }
