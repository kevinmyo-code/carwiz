package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.FreezeFrame
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import app.otto.obd.MonitorTests
import app.otto.obd.ReadyAdapter
import app.otto.obd.Reading
import kotlin.time.Duration
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull

sealed interface OnDemand<out T> {
    data object NoAdapter : OnDemand<Nothing>
    data object LinkLost : OnDemand<Nothing>
    data object TookTooLong : OnDemand<Nothing>
    data class Done<out T>(val reading: Reading<T>) : OnDemand<T>
}

class OnDemandReads internal constructor(private val ready: StateFlow<ReadyAdapter?>, private val log: DebugLog) {
    suspend fun freezeFrame(within: Duration): OnDemand<FreezeFrame> = read("freeze frame", within) { it.freezeFrame() }

    suspend fun monitorTests(within: Duration): OnDemand<MonitorTests> = read("monitor tests", within) { it.monitorTests() }

    private suspend fun <T> read(what: String, within: Duration, reading: suspend (ReadyAdapter) -> Reading<T>): OnDemand<T> {
        val adapter = ready.value ?: return OnDemand.NoAdapter
        val outcome = try {
            withTimeoutOrNull(within) { OnDemand.Done(reading(adapter)) } ?: OnDemand.TookTooLong
        } catch (_: LinkClosedException) {
            OnDemand.LinkLost
        }
        log.write(LogTopic.Live, "$what asked during the call: $outcome")
        return outcome
    }
}
