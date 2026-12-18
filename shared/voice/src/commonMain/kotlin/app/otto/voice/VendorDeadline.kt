package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

suspend fun <T : Any> TurnTimer.within(wait: VendorWait, block: suspend () -> T): T {
    val started = stopwatch()
    val answer = failingAs(wait, started) { withTimeoutOrNull(wait.limitMs.milliseconds) { block() } }
    return answer ?: throw late(wait, started)
}

suspend fun <T : Any> TurnTimer.within(wait: VendorWait, cutAt: VendorWait, keepWaiting: () -> Boolean, block: suspend () -> T): T = within(wait) {
    coroutineScope {
        val started = stopwatch()
        val cut = launch {
            delay(cutAt.limitMs.milliseconds)
            if (!keepWaiting()) throw late(cutAt, started)
        }
        block().also { cut.cancel() }
    }
}

fun <T> Flow<T>.eachWithin(first: VendorWait, next: VendorWait, timer: TurnTimer): Flow<T> = channelFlow {
    var waiting = first
    var started = timer.stopwatch()
    var deadline = deadline(first, timer)
    timer.failingAs({ waiting }, { started }) {
        collect {
            deadline.cancel()
            send(it)
            waiting = next
            started = timer.stopwatch()
            deadline = deadline(next, timer)
        }
    }
    deadline.cancel()
}

private suspend fun <T> TurnTimer.failingAs(wait: VendorWait, started: TimeMark, block: suspend () -> T): T =
    failingAs({ wait }, { started }, block)

private suspend fun <T> TurnTimer.failingAs(wait: () -> VendorWait, started: () -> TimeMark, block: suspend () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: VendorTrouble) {
    throw e
} catch (e: DailyLimitReached) {
    throw e
} catch (e: AccountRefused) {
    throw e
} catch (e: Exception) {
    vendorFailed(wait(), started(), VendorFailure.describe(e))
    throw VendorFailure(wait(), e)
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
