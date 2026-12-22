package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface SpeechToText {
    val heardSoFar: Flow<String>

    fun listenFor(words: () -> ExpectedWords) {}

    suspend fun warmUp()

    suspend fun awaitSetUp()

    fun send(window: AudioWindow)

    fun flushHeard() {}

    fun heardMore() {}

    suspend fun finishTurn(soFar: (String) -> Unit = {}, steps: (SpeechToTextStep) -> Unit): String

    fun close()
}
