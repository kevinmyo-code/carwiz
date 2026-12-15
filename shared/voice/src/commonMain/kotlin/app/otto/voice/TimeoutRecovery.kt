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

    fun warmUp(scope: CoroutineScope): Deferred<Boolean> = warmUp(scope, TurnAsker.User)

    suspend fun <T> answerOnceWarm(scope: CoroutineScope, asker: TurnAsker, question: suspend () -> T, answer: (T) -> Flow<ReplyText>): Flow<ReplyText> {
        val last = checkNotNull(warmedUp) { "a turn ended before the call warmed up" }
        val thisTurns = if (last.isCompleted && !last.await()) warmUp(scope, asker) else last
        return flow {
            val asked = question()
            if (thisTurns.await()) emitAll(answer(asked))
        }
    }

    suspend fun apologiseWhenVendorFails(asker: TurnAsker, afterTrouble: () -> Unit = {}, reply: suspend () -> Unit) {
        try {
            reply()
        } catch (nothing: NothingHeard) {
            timer.turnDropped(nothing.missed)
        } catch (trouble: VendorTrouble) {
            afterTrouble()
            apologise(trouble, asker)
        }
    }

    suspend fun skipOpeningWhenVendorFails(opening: suspend () -> Unit) {
        try {
            opening()
        } catch (trouble: VendorTrouble) {
            timer.openingSkipped(trouble.wait)
        }
    }

    private fun warmUp(scope: CoroutineScope, asker: TurnAsker): Deferred<Boolean> = scope.async { warmedUp(asker) }.also { warmedUp = it }

    private suspend fun warmedUp(asker: TurnAsker): Boolean = try {
        timer.within(VendorWait.WarmUp) { warmUp() }
        warmedUpOnce.value = true
        true
    } catch (trouble: VendorTrouble) {
        apologise(trouble, asker)
        false
    }

    private fun apologise(trouble: VendorTrouble, asker: TurnAsker) {
        if (asker.apology == null) return
        speechOut.apologise(asker)
        timer.apologyPlayed(ApologyReason.Vendor(trouble.wait))
    }
}
