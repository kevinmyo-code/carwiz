package app.otto.voice.demo

import app.otto.voice.ReplyAudio
import app.otto.voice.TextToSpeech
import app.otto.voice.Tone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class SilentTextToSpeech : TextToSpeech {
    override suspend fun warmUp() = Unit

    override fun speak(sentence: String, tone: Tone): Flow<ReplyAudio> {
        val words = sentence.split(" ").count { it.isNotBlank() }
        return flowOf(ReplyAudio(ShortArray(words * SAMPLES_PER_WORD)))
    }

    override fun close() = Unit

    private companion object {
        const val SAMPLES_PER_WORD = ReplyAudio.SAMPLE_RATE_HZ / 4
    }
}
