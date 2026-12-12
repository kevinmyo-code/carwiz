package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface SpeechToText {
    val heardSoFar: Flow<String>

    suspend fun warmUp()

    suspend fun awaitSetUp()

    fun send(window: AudioWindow)

    suspend fun finishTurn(steps: (SpeechToTextStep) -> Unit): String

    fun close()
}
