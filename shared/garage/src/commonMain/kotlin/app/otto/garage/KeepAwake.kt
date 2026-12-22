package app.otto.garage

import app.otto.obd.DebugLog
import app.otto.obd.LinkClosedException
import app.otto.obd.LogTopic
import app.otto.obd.ReadyAdapter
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

class KeepAwake(private val time: TimeSource, private val needed: Flow<Boolean>, private val pulses: Boolean, private val log: DebugLog = DebugLog.Off) {
    private val keeping = MutableStateFlow(false)
    private val lastSign = MutableStateFlow(time.markNow())

    val awake: StateFlow<Boolean> = keeping.asStateFlow()

    fun carAnswered() {
        lastSign.value = time.markNow()
    }

    suspend fun run(adapter: Flow<ReadyAdapter?>) =
        combine(adapter, needed) { ready, needed -> ready.takeIf { needed } }.distinctUntilChanged().collectLatest { ready ->
            if (ready == null) return@collectLatest
            lastSign.value = time.markNow()
            try {
                while (true) {
                    waitForTheCar(ready)
                    lastSign.first { it.elapsedNow() < WatchIntervals.AWAKE_FOR }
                }
            } catch (_: LinkClosedException) {
                log("keep-awake ended: the link closed")
            } finally {
                keeping.value = false
            }
        }

    private suspend fun waitForTheCar(ready: ReadyAdapter) {
        log("keep-awake started, until the car is silent for ${WatchIntervals.AWAKE_FOR}")
        keeping.value = true
        while (lastSign.value.elapsedNow() < WatchIntervals.AWAKE_FOR) {
            if (pulses) ready.nudge()
            delay(WatchIntervals.PULSE_EVERY)
        }
        keeping.value = false
        log("keep-awake stopped: the car was silent for ${WatchIntervals.AWAKE_FOR}")
    }

    private fun log(message: String) = log.write(LogTopic.Ble, message)
}
