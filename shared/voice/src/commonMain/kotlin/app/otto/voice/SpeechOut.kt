package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface SpeechOut {
    val playing: Boolean

    fun pickUp(): Clip

    suspend fun warmUp()

    suspend fun speak(reply: Flow<String>, onAudio: () -> Unit)

    fun apologise()

    fun stop()
}
