package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.FreezeFrame
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import app.otto.obd.MonitorTests
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

sealed interface CallRead<out T> {
    data object NoAdapter : CallRead<Nothing>
    data object InProgress : CallRead<Nothing>
    data object LinkLost : CallRead<Nothing>
    data class Done<out T>(val reading: Reading<T>) : CallRead<T>
}

enum class ReadsFor { Nobody, Screen, Call }

class CallReads(private val time: TimeSource, private val log: DebugLog = DebugLog.Off) {
    private val frame = MutableStateFlow<CallRead<FreezeFrame>>(CallRead.NoAdapter)
    private val tests = MutableStateFlow<CallRead<MonitorTests>>(CallRead.NoAdapter)
    private val forgotten = MutableStateFlow(0)

    @Volatile
    private var testsReadAt: TimeMark? = null

    val testsNow: StateFlow<CallRead<MonitorTests>> = tests.asStateFlow()

    suspend fun run(wantedBy: Flow<ReadsFor>, adapter: Flow<ReadyAdapter?>) {
        wantedBy.distinctUntilChanged().collectLatest { reader ->
            frame.value = CallRead.NoAdapter
            tests.value = CallRead.NoAdapter
            if (reader != ReadsFor.Nobody) combine(adapter, forgotten) { ready, _ -> ready }.collectLatest { ready -> if (ready == null) markUnread(CallRead.NoAdapter) else readUntilDone(ready) }
        }
    }

    fun forget() {
        log("call reads forgotten: they are from another car")
        frame.value = CallRead.InProgress
        tests.value = CallRead.InProgress
        forgotten.update { it + 1 }
    }

    suspend fun freezeFrame(within: Duration): CallRead<FreezeFrame> = settled(frame, within)

    suspend fun monitorTests(within: Duration, fresh: Boolean): CallRead<MonitorTests> {
        if (fresh) readTestsAgain()
        return settled(tests, within)
    }

    fun readTestsAgain() {
        if (tests.value !is CallRead.Done || testsJustRead()) return
        log("monitor tests read again for fresh misfire counts")
        tests.value = CallRead.InProgress
        forgotten.update { it + 1 }
    }

    private fun testsJustRead(): Boolean = tests.value.isRead() && testsReadAt?.let { it.elapsedNow() < FRESH_FOR } == true

    private suspend fun <T> settled(state: MutableStateFlow<CallRead<T>>, within: Duration): CallRead<T> =
        state.value.takeIf { it != CallRead.InProgress }
            ?: withTimeoutOrNull(within) { state.first { it != CallRead.InProgress } }
            ?: CallRead.InProgress

    private suspend fun readUntilDone(ready: ReadyAdapter) {
        try {
            while (true) {
                markUnread(CallRead.InProgress)
                val frameRead = read(frame, "freeze frame") { ready.freezeFrame() }
                val testsRead = read(tests, "monitor tests") { ready.monitorTests().also { testsReadAt = time.markNow() } }
                if (frameRead && testsRead) return
                delay(LiveRecorder.ASK_AGAIN_AFTER)
            }
        } catch (_: LinkClosedException) {
            log("link closed during a background read")
            markUnread(CallRead.LinkLost)
        }
    }

    private suspend fun <T> read(state: MutableStateFlow<CallRead<T>>, what: String, reading: suspend () -> Reading<T>): Boolean {
        if (state.value.isRead()) return true
        val result = reading()
        log("$what read for the call: $result")
        state.value = CallRead.Done(result)
        return result is Reading.Read
    }

    private fun markUnread(next: CallRead<Nothing>) {
        frame.markUnread(next)
        tests.markUnread(next)
    }

    private fun <T> MutableStateFlow<CallRead<T>>.markUnread(next: CallRead<Nothing>) = update { if (it.isRead()) it else next }

    private fun CallRead<*>.isRead(): Boolean = this is CallRead.Done && reading is Reading.Read

    private fun log(message: String) = log.write(LogTopic.Live, message)

    private companion object {
        val FRESH_FOR = 5.seconds
    }
}
