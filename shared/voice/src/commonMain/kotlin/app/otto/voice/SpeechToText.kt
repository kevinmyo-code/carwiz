package app.otto.voice

interface SpeechToText {
    suspend fun warmUp()

    fun send(window: AudioWindow)

    suspend fun finishTurn(): String
}
