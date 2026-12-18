package app.otto.voice.demo

import app.otto.voice.AudioWindow
import app.otto.voice.SpeechToText
import app.otto.voice.SpeechToTextStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class DemoSpeechToText : SpeechToText {
    override val heardSoFar: Flow<String> = emptyFlow()

    override suspend fun warmUp() = Unit

    override suspend fun awaitSetUp() = Unit

    override fun send(window: AudioWindow) = Unit

    override suspend fun finishTurn(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String = HEARD

    override fun close() = Unit

    companion object {
        const val HEARD = "(demo speech to text) What do my codes mean?"
    }
}
