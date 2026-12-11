package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
    val deadline = deadline(wait, timer)
    collect {
        deadline.cancel()
        send(it)
    }
    deadline.cancel()
}

fun <T> Flow<T>.eachWithin(first: VendorWait, next: VendorWait, timer: TurnTimer): Flow<T> = channelFlow {
    var deadline = deadline(first, timer)
    collect {
        deadline.cancel()
        send(it)
        deadline = deadline(next, timer)
    }
    deadline.cancel()
}

private fun CoroutineScope.deadline(wait: VendorWait, timer: TurnTimer): Job {
    val started = timer.stopwatch()
    return launch {
        delay(wait.limitMs.milliseconds)
        throw timer.late(wait, started)
    }
}

private fun TurnTimer.late(wait: VendorWait, started: TimeMark): VendorTimeout {
    timedOut(wait, started)
    return VendorTimeout(wait)
}
