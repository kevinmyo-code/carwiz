package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class ModelRewarm(private val answerer: Answerer, private val speechOut: SpeechOut, private val timer: TurnTimer) {
    private var lastTurn = timer.stopwatch()

    fun turnStarted(scope: CoroutineScope) {
        val quiet = lastTurn.elapsedNow()
        lastTurn = timer.stopwatch()
        if (quiet >= AFTER) scope.launch { rewarm(quiet) }
    }

    private suspend fun rewarm(quiet: Duration) {
        val started = timer.stopwatch()
        try {
            coroutineScope {
                launch { warmSpeech(quiet) }
                answerer.warmUp()
            }
            timer.modelRewarmed(quiet, started)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            timer.modelRewarmFailed(quiet, e)
        }
    }

    private suspend fun warmSpeech(quiet: Duration) {
        try {
            speechOut.warmUp()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            timer.modelRewarmFailed(quiet, e)
        }
    }

    companion object {
        val AFTER = 30.seconds
    }
}
