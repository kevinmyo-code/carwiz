package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

suspend fun <T : Any> TurnTimer.within(wait: VendorWait, block: suspend () -> T): T {
    val started = stopwatch()
    return withTimeoutOrNull(wait.limitMs.milliseconds) { block() } ?: throw late(wait, started)
}

fun <T> Flow<T>.firstWithin(wait: VendorWait, timer: TurnTimer): Flow<T> = channelFlow {
    val started = timer.stopwatch()
    val deadline = launch {
        delay(wait.limitMs.milliseconds)
        throw timer.late(wait, started)
    }
    collect {
        deadline.cancel()
        send(it)
    }
    deadline.cancel()
}

private fun TurnTimer.late(wait: VendorWait, started: TimeMark): VendorTimeout {
    timedOut(wait, started)
    return VendorTimeout(wait)
}
