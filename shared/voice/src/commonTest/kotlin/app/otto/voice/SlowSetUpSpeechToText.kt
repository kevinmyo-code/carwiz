package app.otto.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow

class SlowSetUpSpeechToText(
    private val clock: TestClock,
    private val setUpMs: Long,
    private val finalTextMs: Long = 200,
    private val heard: List<String> = listOf("Any codes on my car?"),
) : SpeechToText {
    private val setUp = CompletableDeferred<Unit>()
    private var closedBeforeSetUp = false
    private var turns = 0
    override val heardSoFar = MutableSharedFlow<String>()
    val closedAtMs = mutableListOf<Long>()

    override suspend fun warmUp() {
        delay(setUpMs)
        check(!closedBeforeSetUp) { "the socket closed before its setup completed" }
        setUp.complete(Unit)
    }

    override suspend fun awaitSetUp() = setUp.join()

    override fun send(window: AudioWindow) = Unit

    override suspend fun finishTurn(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String = try {
        val turn = turns++
        setUp.await()
        delay(finalTextMs)
        heard[turn % heard.size]
    } finally {
        if (!setUp.isCompleted) closedBeforeSetUp = true
    }

    override fun close() {
        closedAtMs += clock.nowMs
    }
}
