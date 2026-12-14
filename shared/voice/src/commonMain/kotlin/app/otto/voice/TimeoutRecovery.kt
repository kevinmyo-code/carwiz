package app.otto.voice

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class TimeoutRecovery(
    private val speechOut: SpeechOut,
    private val timer: TurnTimer,
    private val warmUp: suspend () -> Unit,
) {
    private var warmedUp: Deferred<Boolean>? = null
    private val warmedUpOnce = MutableStateFlow(false)
    val warm: Boolean get() = warmedUpOnce.value

    fun warmUp(scope: CoroutineScope): Deferred<Boolean> = scope.async { warmedUp() }.also { warmedUp = it }

    suspend fun <T> answerOnceWarm(scope: CoroutineScope, question: suspend () -> T, answer: (T) -> Flow<ReplyText>): Flow<ReplyText> {
        val last = checkNotNull(warmedUp) { "a turn ended before the call warmed up" }
        val thisTurns = if (last.isCompleted && !last.await()) warmUp(scope) else last
        return flow {
            val asked = question()
            if (thisTurns.await()) emitAll(answer(asked))
        }
    }

    suspend fun apologiseWhenVendorFails(afterTrouble: () -> Unit = {}, reply: suspend () -> Unit) {
        try {
            reply()
        } catch (nothing: NothingHeard) {
            timer.turnDropped(nothing.missed)
        } catch (trouble: VendorTrouble) {
            afterTrouble()
            apologise(trouble)
        }
    }

    suspend fun skipOpeningWhenVendorFails(opening: suspend () -> Unit) {
        try {
            opening()
        } catch (trouble: VendorTrouble) {
            timer.openingSkipped(trouble.wait)
        }
    }

    private suspend fun warmedUp(): Boolean = try {
        timer.within(VendorWait.WarmUp) { warmUp() }
        warmedUpOnce.value = true
        true
    } catch (trouble: VendorTrouble) {
        apologise(trouble)
        false
    }

    private fun apologise(trouble: VendorTrouble) {
        speechOut.apologise()
        timer.apologyPlayed(ApologyReason.Vendor(trouble.wait))
    }
}
