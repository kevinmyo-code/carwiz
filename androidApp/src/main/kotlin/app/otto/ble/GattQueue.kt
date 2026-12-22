package app.otto.ble

import app.otto.obd.DebugLog
import app.otto.obd.LogTopic
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

internal class GattQueue(private val log: DebugLog) {
    private val turn = Mutex()
    private var inFlight: Deferred<*>? = null

    suspend fun <R : Deferred<*>> start(expect: () -> R, operation: () -> Boolean): R? = turn.withLock {
        inFlight?.let { previous ->
            if (withTimeoutOrNull(LOST_REPLY) { previous.join() } == null) {
                log.write(LogTopic.Ble, "previous GATT operation unanswered after $LOST_REPLY, going ahead")
            }
        }
        val reply = expect()
        val started = startedByAndroid(operation)
        inFlight = if (started) reply else null
        if (started) reply else null
    }

    private fun startedByAndroid(operation: () -> Boolean): Boolean = try {
        operation()
    } catch (e: RuntimeException) {
        log.write(LogTopic.Ble, "Android's Bluetooth did not take the GATT operation: $e")
        false
    }

    private companion object {
        val LOST_REPLY = 2.seconds
    }
}
