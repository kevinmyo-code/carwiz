package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow

interface SpeechOut {
    val playing: Boolean

    fun ring()

    fun greeting(opening: Opening): OttoLine

    suspend fun say(line: OttoLine, onSpoken: (chars: Int) -> Unit = {}, onStart: (heardIn: Duration) -> Unit)

    suspend fun warmUp()

    suspend fun speak(reply: Flow<String>, onSpoken: (chars: Int) -> Unit = {}, onAudio: () -> Unit)

    fun apologise()

    fun limitReached(): OttoLine

    suspend fun finishPlaying()

    fun stop()
}
