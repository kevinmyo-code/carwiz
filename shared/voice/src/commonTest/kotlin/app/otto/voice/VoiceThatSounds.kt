package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList

class VoiceThatSounds(private val sounds: suspend FlowCollector<SpeechSound>.() -> Unit) : TextToSpeech {
    override suspend fun warmUp() = Unit

    override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = flow {
        sentences.toList()
        sounds()
    }

    override fun close() = Unit
}
