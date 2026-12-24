package app.otto.voice

import kotlin.time.Duration
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class SentenceSpeech(
    private val textToSpeech: TextToSpeech,
    speaker: Speaker,
    private val clips: ClipPicker,
    private val timer: TurnTimer,
) : SpeechOut {
    private val speaker = TimedSpeaker(speaker, timer)
    private val playingOrQueued = mutableListOf<SpokenSentence>()
    private var lowered = false
    override val playing: Boolean get() = speaker.playing

    override fun ring() = when (val ring = clips.ring()) {
        is Ring.Recorded -> speaker.play(ring.clip)
        Ring.Tone -> speaker.play(RingTone.audio)
    }

    override fun greeting(opening: Opening): Greeting = clips.greeting(opening)

    override fun introduction(opening: Opening): Greeting = clips.introduction(opening)

    override suspend fun say(line: OttoLine, onSpoken: (SpokenSentence) -> Unit, onStart: (heardIn: Duration) -> Unit) = when (line) {
        is OttoLine.Recorded -> {
            val heardIn = speaker.untilQuiet
            speaker.play(line.clip)
            val endsIn = speaker.untilQuiet
            if (endsIn > heardIn) onSpoken(queued(SpokenSentence(line.words.length, timer.stopwatch() + heardIn, timer.stopwatch() + endsIn)))
            onStart(heardIn)
        }
        is OttoLine.Spoken -> say(ReplyText(line.words, line.tone), onSpoken, onStart)
    }

    override suspend fun warmUp() = textToSpeech.warmUp()

    override suspend fun speak(
        reply: Flow<ReplyText>,
        onSpoken: (SpokenSentence) -> Unit,
        guard: ToneGuard,
        asker: TurnAsker,
        heard: Deferred<FinalWords>?,
        userDone: suspend () -> Unit,
        onAudio: () -> Unit,
    ): Unit = coroutineScope {
        val sounds = if (asker.filler) SoundsBeforeAnswer(speaker, clips, timer) else null
        val soundsDue = launch { sounds?.play(heard, userDone) }
        val answer = reply.onEach { sounds?.answerWritten(it.words) }.onCompletion { sounds?.answerEnded() }
        try {
            spokenAudio(answer, guard, onSpoken, leftToSay = { sounds?.leftToSay(it) ?: it }, onText = timer::answerTextHanded).collectIndexed { index, audio ->
                if (index == 0) {
                    soundsDue.cancel()
                    sounds?.answerAudioCame()
                }
                val behindSound = speaker.untilQuiet
                speaker.play(audio)
                timer.answerAudioHanded(behindSound)
                onAudio()
            }
        } finally {
            soundsDue.cancel()
        }
    }

    override fun apologise(asker: TurnAsker) = speaker.play(clips.next(checkNotNull(asker.apology) { "a $asker turn plays no apology" }))

    override fun stillThere(): OttoLine = clips.stillThere()

    override fun goodbye(goodbye: Goodbye): List<OttoLine> = clips.goodbye(goodbye)

    override suspend fun finishPlaying() = delay(speaker.untilQuiet)

    override fun lower(on: Boolean) {
        if (on == lowered) return
        lowered = on
        speaker.volume(if (on) LOWERED else FULL)
    }

    override fun stop() {
        speaker.stop()
        playingOrQueued.forEach(SpokenSentence::stop)
        playingOrQueued.clear()
        timer.speechStopped()
    }

    private suspend fun say(words: ReplyText, onSpoken: (SpokenSentence) -> Unit, onStart: (heardIn: Duration) -> Unit) {
        var started = false
        spokenAudio(flowOf(words), ToneGuard(), onSpoken).collect { audio ->
            val heardIn = speaker.untilQuiet
            speaker.play(audio)
            if (!started) onStart(heardIn)
            started = true
        }
        if (!started) onStart(Duration.ZERO)
    }

    private fun spokenAudio(
        reply: Flow<ReplyText>,
        guard: ToneGuard,
        onSpoken: (SpokenSentence) -> Unit,
        leftToSay: (String) -> String = { it },
        onText: () -> Unit = {},
    ): Flow<ReplyAudio> = flow {
        coroutineScope {
            var countedTo = 0
            for (run in ReplySentences(guard, leftToSay, timer::toneGuarded).of(this, reply)) countedTo = speakRun(run, countedTo, onSpoken, onText)
        }
    }

    private suspend fun FlowCollector<ReplyAudio>.speakRun(run: SpeechRun, countedBefore: Int, onSpoken: (SpokenSentence) -> Unit, onText: () -> Unit): Int {
        var countedTo = countedBefore
        var taken = 0
        while (run.sentences.drop(taken).firstOrNull() != null) {
            val first = taken
            val rest = run.sentences.drop(first).onEach {
                taken++
                onText()
            }
            val tone = if (first == 0) run.tone else run.tone.afterOpening
            countedTo = emitAudio(textToSpeech.speak(rest, tone), run, first, countedTo, onSpoken)
            if (taken == first) taken++
        }
        return countedTo
    }

    private suspend fun FlowCollector<ReplyAudio>.emitAudio(sounds: Flow<SpeechSound>, run: SpeechRun, first: Int, countedBefore: Int, onSpoken: (SpokenSentence) -> Unit): Int {
        var countedTo = countedBefore
        var sentence = first
        var spoken: SpokenSentence? = null
        sounds.eachWithin(VendorWait.TextToSpeechFirstAudio, VendorWait.TextToSpeechNextAudio, timer).withoutLeadingSilence(speaker::quietFor, timer::silenceCut).collect { sound ->
            when (sound) {
                SpeechSound.SentenceEnd -> {
                    spoken = null
                    sentence++
                }
                is SpeechSound.Audio -> {
                    val startsAt = timer.stopwatch() + speaker.untilQuiet
                    emit(sound.audio)
                    val endsAt = timer.stopwatch() + speaker.untilQuiet
                    spoken?.playsUntil(endsAt) ?: queued(SpokenSentence(run.endOf(sentence) - countedTo, startsAt, endsAt)).also {
                        spoken = it
                        countedTo += it.chars
                        onSpoken(it)
                    }
                }
            }
        }
        return countedTo
    }

    private fun queued(sentence: SpokenSentence): SpokenSentence {
        playingOrQueued.removeAll { it.heard }
        playingOrQueued += sentence
        return sentence
    }

    private companion object {
        const val FULL = 1f
        const val LOWERED = 0.5f
    }
}
