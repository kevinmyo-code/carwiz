package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class SentenceSpeech(
    private val textToSpeech: TextToSpeech,
    private val speaker: Speaker,
    private val clips: ClipPicker,
    private val timer: TurnTimer,
) : SpeechOut {
    override val playing: Boolean get() = speaker.playing

    override fun ring() = when (val ring = clips.ring()) {
        is Ring.Recorded -> speaker.play(ring.clip)
        Ring.Tone -> speaker.play(RingTone.audio)
    }

    override fun greeting(opening: Opening): OttoLine = clips.greeting(opening)

    override suspend fun say(line: OttoLine, onStart: (heardIn: Duration) -> Unit) = when (line) {
        is OttoLine.Recorded -> {
            val heardIn = speaker.untilQuiet
            speaker.play(line.clip)
            onStart(heardIn)
        }
        is OttoLine.Spoken -> say(line.words, onStart)
    }

    override suspend fun warmUp() = textToSpeech.warmUp()

    override suspend fun speak(reply: Flow<String>, onAudio: () -> Unit): Unit = coroutineScope {
        val filler = launch {
            delay(FILLER_AFTER_TURN_END_MS)
            speaker.play(clips.next(ClipKind.Filler))
        }
        try {
            spokenAudio(reply).collectIndexed { index, audio ->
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

    override fun limitReached(): OttoLine = OttoLine.Recorded(clips.next(ClipKind.LimitReached))

    override suspend fun finishPlaying() = delay(speaker.untilQuiet)

    override fun stop() {
        speaker.stop()
        timer.speechStopped()
    }

    private suspend fun say(words: String, onStart: (heardIn: Duration) -> Unit) {
        var started = false
        spokenAudio(flowOf(words)).collect { audio ->
            val heardIn = speaker.untilQuiet
            speaker.play(audio)
            if (!started) onStart(heardIn)
            started = true
        }
        if (!started) onStart(Duration.ZERO)
    }

    private fun spokenAudio(reply: Flow<String>): Flow<ReplyAudio> = flow {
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
