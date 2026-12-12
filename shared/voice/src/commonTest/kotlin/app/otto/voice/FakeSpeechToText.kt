package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeSpeechToText(
    private val clock: TestClock,
    private val heard: List<String> = listOf("Any codes on my car?"),
    private val warmUpMs: List<Long> = listOf(500),
    private val finalTextMs: List<Long> = listOf(200),
) : SpeechToText {
    val sent = mutableListOf<AudioWindow>()
    override val heardSoFar = MutableSharedFlow<String>()
    var closes = 0
        private set
    private var turns = 0
    private var warmUps = 0
    var readyAtMs: Long? = null
        private set

    override suspend fun warmUp() {
        delay(warmUpMs[warmUps++ % warmUpMs.size])
        readyAtMs = clock.nowMs
    }

    override suspend fun awaitSetUp() = Unit

    override fun send(window: AudioWindow) {
        sent += window
    }

    override suspend fun finishTurn(steps: (SpeechToTextStep) -> Unit): String {
        val turn = turns++
        delay(finalTextMs[turn % finalTextMs.size])
        return heard[turn % heard.size].also { steps(SpeechToTextStep.Final(it.length)) }
    }

    override fun close() {
        closes++
    }
}
