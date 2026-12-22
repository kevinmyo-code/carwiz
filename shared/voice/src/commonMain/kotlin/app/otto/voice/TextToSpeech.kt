package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface TextToSpeech {
    suspend fun warmUp()

    fun speak(run: Flow<SpeechPiece>, tone: Tone): Flow<SpeechSound>

    fun close()
}

sealed interface SpeechPiece {
    data class Words(val text: String) : SpeechPiece

    data object SentenceEnd : SpeechPiece
}

sealed interface SpeechSound {
    class Audio(val audio: ReplyAudio) : SpeechSound

    data object SentenceEnd : SpeechSound
}
