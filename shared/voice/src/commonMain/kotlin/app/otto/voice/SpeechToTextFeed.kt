package app.otto.voice

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
        awaitSetUp()
        val asked = timer.stopwatch()
        val words = timer.within(VendorWait.SpeechToTextFinal) { speechToText.finishTurn() }
        if (words.isNotBlank()) return words
        timer.heardNoWords(asked)
        throw NoWordsHeard()
    }

    private suspend fun awaitSetUp() {
        val waited = timer.stopwatch()
        try {
            timer.within(VendorWait.SpeechToTextSetUp) { speechToText.awaitSetUp() }
        } catch (late: VendorTimeout) {
            speechToText.close()
            throw late
        }
        timer.speechToTextSetUpWaited(waited)
    }

    companion object {
        const val PRE_ROLL_WINDOWS = BargeInGate.SPAN_WINDOWS + 1
    }
}
