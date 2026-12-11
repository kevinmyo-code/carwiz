package app.otto.voice

import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.launch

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

    override suspend fun speak(reply: Flow<String>, onAudio: () -> Unit): Unit = coroutineScope {
        val filler = launch {
            delay(FILLER_AFTER_TURN_END_MS)
            speaker.play(clips.next(ClipKind.Filler))
        }
        try {
            val splitter = SentenceSplitter()
            reply.buffer(Channel.UNLIMITED).collect { delta -> splitter.feed(delta).forEach { say(it, filler, onAudio) } }
            splitter.flush()?.let { say(it, filler, onAudio) }
        } finally {
            filler.cancel()
        }
    }

    override fun apologise() = speaker.play(clips.next(ClipKind.Apology))

    override fun stop() {
        speaker.stop()
        timer.speechStopped()
    }

    private suspend fun say(sentence: String, filler: Job, onAudio: () -> Unit) = textToSpeech.speak(sentence).firstWithin(VendorWait.TextToSpeechFirstAudio, timer).collect { audio ->
        filler.cancel()
        speaker.play(audio)
        timer.answerAudioHanded()
        onAudio()
    }

    companion object {
        const val FILLER_AFTER_TURN_END_MS = 1_500L
    }
}
