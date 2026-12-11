package app.otto.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow

class SlowSetUpSpeechToText(private val setUpMs: Long, private val finalTextMs: Long = 200) : SpeechToText {
    private val setUp = CompletableDeferred<Unit>()
    private var closedBeforeSetUp = false
    override val heardSoFar = MutableSharedFlow<String>()

    override suspend fun warmUp() {
        delay(setUpMs)
        check(!closedBeforeSetUp) { "the socket closed before its setup completed" }
        setUp.complete(Unit)
    }

    override suspend fun awaitSetUp() = setUp.join()

    override fun send(window: AudioWindow) = Unit

    override suspend fun finishTurn(): String = try {
        setUp.await()
        delay(finalTextMs)
        "Any codes on my car?"
    } finally {
        if (!setUp.isCompleted) closedBeforeSetUp = true
    }

    override fun close() = Unit
}
