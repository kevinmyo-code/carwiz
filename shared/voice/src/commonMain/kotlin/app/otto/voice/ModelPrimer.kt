package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Deferred

class ModelPrimer(private val answerer: Answerer, private val timer: TurnTimer) {
    suspend fun primeOnceWarm(warmed: Deferred<Boolean>) {
        if (!warmed.await()) return
        val started = timer.stopwatch()
        try {
            answerer.prime()
            timer.modelPrimed(started)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            timer.modelPrimeFailed(e)
        }
    }
}
