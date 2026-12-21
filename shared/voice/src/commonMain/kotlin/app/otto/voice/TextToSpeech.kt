package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface TextToSpeech {
    suspend fun warmUp()

    fun speak(sentence: String, tone: Tone): Flow<ReplyAudio>

    val writing: WrittenSpeech? get() = null

    fun close()
}

fun interface WrittenSpeech {
    fun speak(pieces: Flow<String>, tone: Tone): Flow<ReplyAudio>
}
