package app.otto.voice.demo

import app.otto.voice.ReplyAudio
import app.otto.voice.SpeechSound
import app.otto.voice.TextToSpeech
import app.otto.voice.Tone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transform

class SilentTextToSpeech : TextToSpeech {
    override suspend fun warmUp() = Unit

    override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = sentences.transform { sentence ->
        emit(SpeechSound.Audio(silenceFor(sentence)))
        emit(SpeechSound.SentenceEnd)
    }

    override fun close() = Unit

    private fun silenceFor(text: String): ReplyAudio {
        val words = text.split(" ").count { it.isNotBlank() }
        return ReplyAudio(ShortArray(words * SAMPLES_PER_WORD))
    }

    private companion object {
        const val SAMPLES_PER_WORD = ReplyAudio.SAMPLE_RATE_HZ / 4
    }
}
