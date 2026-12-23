package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class SentenceSpeech(
    private val textToSpeech: TextToSpeech,
    private val speaker: Speaker,
    private val clips: ClipPicker,
    private val timer: TurnTimer,
) : SpeechOut {
    private val playingOrQueued = mutableListOf<SpokenSentence>()
    private val acks = AckChoice(clips.random)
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
        heard: Deferred<String>?,
        onAudio: () -> Unit,
    ): Unit = coroutineScope {
        val started = timer.stopwatch()
        var filler = if (asker.filler) Filler.Due else Filler.Skipped
        val ackDue = launch {
            val said = heard?.await() ?: return@launch
            if (filler == Filler.Due) acks.kindFor(said)?.takeIf(clips::has)?.let { filler = playAck(it) }
        }
        val fillerDue = launch {
            if (filler == Filler.Skipped) return@launch
            delay(FILLER_AFTER_TURN_END_MS)
            filler = when (filler) {
                Filler.TextCame -> skipFiller(FillerSkip.FirstText)
                Filler.Acked -> skipFiller(FillerSkip.Acked)
                else -> playFiller(started)
            }
        }
        val answer = reply.onEach { if (it.words.isNotBlank() && filler == Filler.Due) filler = Filler.TextCame }
        try {
            spokenAudio(answer, guard, onSpoken, onText = timer::answerTextHanded).collectIndexed { index, audio ->
                if (index == 0) giveWay(ackDue, fillerDue, filler)
                speaker.play(audio)
                timer.answerAudioHanded()
                onAudio()
            }
        } finally {
            ackDue.cancel()
            fillerDue.cancel()
        }
    }

    override fun apologise(asker: TurnAsker) = speaker.play(clips.next(checkNotNull(asker.apology) { "a $asker turn plays no apology" }))

    override fun stillThere(): OttoLine = clips.stillThere()

    override fun goodbye(goodbye: Goodbye): List<OttoLine> = clips.goodbye(goodbye)

    override suspend fun finishPlaying() = delay(speaker.untilQuiet)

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
        onText: () -> Unit = {},
    ): Flow<ReplyAudio> = flow {
        coroutineScope {
            var countedTo = 0
            for (run in ReplySentences(guard, timer::toneGuarded).of(this, reply)) countedTo = speakRun(run, countedTo, onSpoken, onText)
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
        sounds.eachWithin(VendorWait.TextToSpeechFirstAudio, VendorWait.TextToSpeechNextAudio, timer).collect { sound ->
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

    private fun playFiller(started: TimeMark): Filler {
        speaker.play(clips.next(ClipKind.Filler))
        timer.fillerPlayed(started)
        return Filler.Played
    }

    private fun playAck(kind: ClipKind): Filler {
        speaker.play(clips.next(kind))
        timer.ackPlayed(kind)
        return Filler.Acked
    }

    private fun skipFiller(reason: FillerSkip): Filler {
        timer.fillerSkipped(reason)
        return Filler.Skipped
    }

    private fun giveWay(ackDue: Job, fillerDue: Job, filler: Filler) {
        ackDue.cancel()
        fillerDue.cancel()
        when (filler) {
            Filler.Due, Filler.TextCame -> skipFiller(FillerSkip.FirstAudio)
            Filler.Played -> speaker.stop()
            Filler.Acked, Filler.Skipped -> Unit
        }
    }

    private enum class Filler { Due, TextCame, Acked, Played, Skipped }

    companion object {
        const val FILLER_AFTER_TURN_END_MS = 1_500L
    }
}
