package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class TimeoutRecovery(
    private val speechOut: SpeechOut,
    private val timer: TurnTimer,
    private val warmUp: suspend () -> Unit,
) {
    private var warmedUp: Deferred<Boolean>? = null

    fun warmUp(scope: CoroutineScope): Deferred<Boolean> = scope.async { warmedUp() }.also { warmedUp = it }

    suspend fun answerOnceWarm(scope: CoroutineScope, question: suspend () -> String, answer: (String) -> Flow<String>): Flow<String> {
        val last = checkNotNull(warmedUp) { "a turn ended before the call warmed up" }
        val thisTurns = if (last.isCompleted && !last.await()) warmUp(scope) else last
        return flow {
            val asked = question()
            if (thisTurns.await()) emitAll(answer(asked))
        }
    }

    suspend fun apologiseWhenVendorFails(reply: suspend () -> Unit) {
        try {
            reply()
        } catch (trouble: VendorTrouble) {
            speechOut.apologise()
        }
    }

    private suspend fun warmedUp(): Boolean = try {
        timer.within(VendorWait.WarmUp) { warmUp() }
        true
    } catch (trouble: VendorTrouble) {
        speechOut.apologise()
        false
    }
}
