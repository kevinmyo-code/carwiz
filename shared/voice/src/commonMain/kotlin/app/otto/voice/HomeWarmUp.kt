package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch

class HomeWarmUp(
    private val speech: SpeechPreconnect,
    private val scope: CoroutineScope,
    private val clock: TimeSource,
    private val log: VoiceLog,
) {
    private val lastWarmUp = MutableStateFlow<TimeMark?>(null)

    fun homeShown() {
        val now = clock.markNow()
        if (lastWarmUp.getAndUpdate { last -> if (last.recent()) last else now }.recent()) return
        scope.launch { log.write(warmUp(now)) }
    }

    private suspend fun warmUp(started: TimeMark): String = try {
        when (val outcome = speech.preconnect()) {
            Preconnect.Warmed -> "speech_warm done ms=${started.elapsedNow().inWholeMilliseconds}"
            is Preconnect.Skipped -> "speech_warm skipped reason=${outcome.reason}"
            is Preconnect.Refused -> "speech_warm failed reason=http_${outcome.status}"
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        "speech_warm failed reason=${e::class.simpleName}"
    }

    private fun TimeMark?.recent(): Boolean = this != null && elapsedNow() < AGAIN_AFTER

    companion object {
        val AGAIN_AFTER = 30.seconds
    }
}
