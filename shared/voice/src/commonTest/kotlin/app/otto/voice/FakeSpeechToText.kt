package app.otto.voice

import kotlinx.coroutines.delay

class FakeSpeechToText(
    private val clock: TestClock,
    private val heard: String = "Any codes on my car?",
    private val warmUpMs: Long = 500,
    private val finalTextMs: Long = 200,
) : SpeechToText {
    var windowsSent = 0
        private set
    var readyAtMs: Long? = null
        private set

    override suspend fun warmUp() {
        delay(warmUpMs)
        readyAtMs = clock.nowMs
    }

    override fun send(window: AudioWindow) {
        windowsSent++
    }

    override suspend fun finishTurn(): String {
        delay(finalTextMs)
        return heard
    }
}
