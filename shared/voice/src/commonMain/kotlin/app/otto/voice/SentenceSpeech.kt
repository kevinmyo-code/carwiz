package app.otto.voice

import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

class SentenceSpeech(
    private val textToSpeech: TextToSpeech,
    private val speaker: Speaker,
    private val clips: ClipPicker,
    private val timer: TurnTimer,
) : SpeechOut {
    override val playing: Boolean get() = speaker.playing

    override fun pickUp(): Clip {
        val clip = clips.next(ClipKind.Pickup)
        speaker.play(clip)
        timer.pickupHanded()
        return clip
    }

    override suspend fun warmUp() = textToSpeech.warmUp()

    override suspend fun speak(reply: Flow<String>, onAudio: () -> Unit): Unit = coroutineScope {
        val filler = launch {
            delay(FILLER_AFTER_TURN_END_MS)
            speaker.play(clips.next(ClipKind.Filler))
        }
        try {
            answerAudio(reply).collectIndexed { index, audio ->
                if (index == 0) giveWay(filler)
                speaker.play(audio)
                timer.answerAudioHanded()
                onAudio()
            }
        } finally {
            filler.cancel()
        }
    }

    override fun apologise() = speaker.play(clips.next(ClipKind.Apology))

    override fun stop() {
        speaker.stop()
        timer.speechStopped()
    }

    private fun answerAudio(reply: Flow<String>): Flow<ReplyAudio> = flow {
        val splitter = SentenceSplitter()
        reply.buffer(Channel.UNLIMITED).collect { delta -> splitter.feed(delta).forEach { emitAll(audioOf(it)) } }
        splitter.flush()?.let { emitAll(audioOf(it)) }
    }

    private fun audioOf(sentence: String): Flow<ReplyAudio> =
        textToSpeech.speak(sentence).eachWithin(VendorWait.TextToSpeechFirstAudio, VendorWait.TextToSpeechNextAudio, timer)

    private fun giveWay(filler: Job) {
        if (filler.isCompleted) speaker.stop()
        filler.cancel()
    }

    companion object {
        const val FILLER_AFTER_TURN_END_MS = 1_500L
    }
}
