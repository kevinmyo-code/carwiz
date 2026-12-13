package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow

interface SpeechOut {
    val playing: Boolean

    fun ring()

    fun greeting(opening: Opening): OttoLine

    suspend fun say(line: OttoLine, onStart: (heardIn: Duration) -> Unit)

    suspend fun warmUp()

    suspend fun speak(reply: Flow<String>, onAudio: () -> Unit)

    fun apologise()

    fun limitReached(): OttoLine

    suspend fun finishPlaying()

    fun stop()
}
