package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface TextToSpeech {
    suspend fun warmUp()

    fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound>

    fun close()
}

sealed interface SpeechSound {
    class Audio(val audio: ReplyAudio) : SpeechSound

    data object SentenceEnd : SpeechSound
}
