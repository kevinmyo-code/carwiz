package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.collectIndexed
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
            spokenAudio(answer, guard, onSpoken).collectIndexed { index, audio ->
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

    private fun spokenAudio(reply: Flow<ReplyText>, guard: ToneGuard, onSpoken: (SpokenSentence) -> Unit): Flow<ReplyAudio> = flow {
        val splitter = SentenceSplitter()
        val text = StringBuilder()
        val toneFrom = mutableListOf<Pair<Int, Tone>>()
        var splitTo = 0
        var countedTo = 0
        suspend fun speakAndCount(sentence: String) {
            val start = text.indexOf(sentence, splitTo)
            val end = start + sentence.length
            val tone = guarded(guard, sentence, toneFrom.last { it.first <= start }.second)
            if (speakSentence(sentence, tone, end - countedTo, onSpoken)) countedTo = end
            splitTo = end
        }
        reply.buffer(Channel.UNLIMITED).collect { delta ->
            if (delta.words.isNotEmpty()) toneFrom += text.length to delta.tone
            text.append(delta.words)
            splitter.feed(delta.words).forEach { speakAndCount(it) }
        }
        splitter.flush()?.let { speakAndCount(it) }
    }

    private fun guarded(guard: ToneGuard, sentence: String, tone: Tone): Tone {
        val droppedBefore = guard.dropped
        return guard.toneOf(sentence, tone).also { if (guard.dropped && !droppedBefore) timer.toneGuarded(tone, it) }
    }

    private suspend fun FlowCollector<ReplyAudio>.speakSentence(sentence: String, tone: Tone, chars: Int, onSpoken: (SpokenSentence) -> Unit): Boolean {
        var spoken: SpokenSentence? = null
        audioOf(sentence, tone).collect { audio ->
            val startsAt = timer.stopwatch() + speaker.untilQuiet
            emit(audio)
            val endsAt = timer.stopwatch() + speaker.untilQuiet
            spoken?.playsUntil(endsAt) ?: queued(SpokenSentence(chars, startsAt, endsAt)).also {
                spoken = it
                onSpoken(it)
            }
        }
        return spoken != null
    }

    private fun queued(sentence: SpokenSentence): SpokenSentence {
        playingOrQueued.removeAll { it.heard }
        playingOrQueued += sentence
        return sentence
    }

    private fun audioOf(sentence: String, tone: Tone): Flow<ReplyAudio> =
        textToSpeech.speak(sentence, tone).eachWithin(VendorWait.TextToSpeechFirstAudio, VendorWait.TextToSpeechNextAudio, timer)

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
