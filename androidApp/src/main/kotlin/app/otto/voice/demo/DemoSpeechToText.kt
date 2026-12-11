package app.otto.voice.demo

import app.otto.voice.AudioWindow
import app.otto.voice.SpeechToText

class DemoSpeechToText : SpeechToText {
    override suspend fun warmUp() = Unit

    override fun send(window: AudioWindow) = Unit

    override suspend fun finishTurn(): String = HEARD

    companion object {
        const val HEARD = "(demo speech to text) What do my codes mean?"
    }
}
