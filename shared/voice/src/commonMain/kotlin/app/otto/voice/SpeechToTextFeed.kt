package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class SpeechToTextFeed(private val speechToText: SpeechToText, private val timer: TurnTimer) {
    private val lock = Mutex()
    private val held = ArrayDeque<AudioWindow>()
    private var open = true

    suspend fun heard(window: AudioWindow) = lock.withLock {
        if (open) {
            speechToText.send(window)
        } else {
            held.addLast(window)
            if (held.size > PRE_ROLL_WINDOWS) held.removeFirst()
        }
    }

    suspend fun userStarted() = lock.withLock {
        held.forEach(speechToText::send)
        held.clear()
        open = true
    }

    suspend fun userFinished() = lock.withLock { open = false }

    suspend fun finalText(): String {
        withTimeoutOrNull(VendorWait.WarmUp.limitMs.milliseconds) { speechToText.awaitSetUp() }
        return timer.within(VendorWait.SpeechToTextFinal) {
            speechToText.finishTurn().also { check(it.isNotBlank()) { "speech to text heard no words" } }
        }
    }

    companion object {
        const val PRE_ROLL_WINDOWS = BargeInGate.SPAN_WINDOWS + 1
    }
}
