package app.otto.voice

import kotlinx.coroutines.flow.Flow

interface TextToSpeech {
    suspend fun warmUp()

    fun speak(sentence: String, tone: Tone): Flow<ReplyAudio>
}
