package app.otto.voice

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer

class SentenceSpeech(
    private val textToSpeech: TextToSpeech,
    private val speaker: Speaker,
    private val clips: ClipPicker,
    private val timer: TurnTimer,
) : SpeechOut {
    override val playing: Boolean get() = speaker.playing

    override fun pickUp() {
        speaker.play(clips.next(ClipKind.Pickup))
        timer.pickupHanded()
    }

    override suspend fun warmUp() = textToSpeech.warmUp()

    override suspend fun speak(reply: Flow<String>, onAudio: () -> Unit) {
        val splitter = SentenceSplitter()
        reply.buffer(Channel.UNLIMITED).collect { delta -> splitter.feed(delta).forEach { say(it, onAudio) } }
        splitter.flush()?.let { say(it, onAudio) }
    }

    override fun stop() {
        speaker.stop()
        timer.speechStopped()
    }

    private suspend fun say(sentence: String, onAudio: () -> Unit) = textToSpeech.speak(sentence).collect { audio ->
        speaker.play(audio)
        timer.answerAudioHanded()
        onAudio()
    }
}
