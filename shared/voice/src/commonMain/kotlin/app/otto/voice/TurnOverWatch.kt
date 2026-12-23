package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration

internal class OverScore(val score: Float, val took: Duration)

internal class TurnOverWatch(private var listener: TurnListener?, private val timer: TurnTimer) {
    private var listening = false
    private var asked = timer.stopwatch()

    suspend fun startTurn(soFar: List<AudioWindow>) {
        listening = ask { it.startTurn() } ?: false
        soFar.forEach { hear(it) }
    }

    suspend fun hear(window: AudioWindow) {
        if (!listening) return
        asked = timer.stopwatch()
        ask { it.hear(window) }
    }

    suspend fun score(): OverScore? = if (listening) ask { OverScore(it.overScore(), asked.elapsedNow()) } else null

    private suspend fun <T> ask(question: suspend (TurnListener) -> T): T? {
        val usable = listener ?: return null
        return try {
            question(usable)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            listener = null
            listening = false
            timer.turnListenerFailed(VendorFailure.describe(e))
            null
        }
    }
}
