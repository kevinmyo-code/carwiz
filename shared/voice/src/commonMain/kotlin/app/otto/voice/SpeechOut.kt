package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.Flow

interface SpeechOut {
    val playing: Boolean

    fun ring()

    fun greeting(opening: Opening): Greeting

    fun introduction(opening: Opening): Greeting

    suspend fun say(line: OttoLine, onSpoken: (SpokenSentence) -> Unit = {}, onStart: (heardIn: Duration) -> Unit)

    suspend fun warmUp()

    suspend fun speak(
        reply: Flow<ReplyText>,
        onSpoken: (SpokenSentence) -> Unit = {},
        guard: ToneGuard = ToneGuard(),
        asker: TurnAsker = TurnAsker.User,
        heard: Deferred<FinalWords>? = null,
        userDone: suspend () -> Unit = {},
        onAudio: () -> Unit,
    )

    fun apologise(asker: TurnAsker)

    fun stillThere(): OttoLine

    fun goodbye(goodbye: Goodbye): List<OttoLine>

    suspend fun finishPlaying()

    fun lower(on: Boolean)

    fun stop()
}
