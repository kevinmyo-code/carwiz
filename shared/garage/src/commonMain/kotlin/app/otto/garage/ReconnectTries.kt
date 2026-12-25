package app.otto.garage

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull

private val FIRST_WAIT = 5.seconds
private val LONGEST_WAIT = 2.minutes
private const val MOST_DOUBLINGS = 10

internal val SLEEP_AFTER_FAILING_FOR = 10.minutes

internal class ReconnectTries(private val time: TimeSource) {
    private val asked = Channel<Unit>(Channel.CONFLATED)
    private var failures = 0
    var failingSince: TimeMark? = null
        private set

    var attempt = 0
        private set

    val wait: Duration get() = (FIRST_WAIT * (1 shl (failures - 1).coerceIn(0, MOST_DOUBLINGS))).coerceAtMost(LONGEST_WAIT)

    val failingFor: Duration get() = failingSince?.elapsedNow() ?: Duration.ZERO

    fun tryNow() {
        asked.trySend(Unit)
    }

    fun begin() {
        asked.tryReceive()
        attempt = 0
        startOver()
    }

    fun linkEnded(hung: Boolean) {
        if (hung) asked.tryReceive() else begin()
    }

    fun failed() {
        if (asked.tryReceive().isSuccess) startOver()
        attempt++
        failures++
        failingSince = failingSince ?: time.markNow()
    }

    fun goOnFailing(since: TimeMark) {
        failingSince = since
    }

    suspend fun <T> untilAsked(work: suspend () -> T): T? = coroutineScope {
        val working = async { work() }
        select {
            working.onAwait { it }
            asked.onReceive {
                working.cancel()
                asked.trySend(Unit)
                null
            }
        }
    }

    suspend fun awaitNext() {
        withTimeoutOrNull(wait) { asked.receive() } ?: return
        startOver()
    }

    private fun startOver() {
        failures = 0
        failingSince = null
    }
}
