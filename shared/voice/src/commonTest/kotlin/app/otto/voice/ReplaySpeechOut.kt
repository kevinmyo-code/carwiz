package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

internal class ReplaySpeechOut(private val clock: TestClock) : SpeechOut {
    private val queued = mutableListOf<SpokenSentence>()
    private var playsUntilMs = 0L
    val handedAtMs = mutableListOf<Long>()
    var writing = false
        private set

    override val playing: Boolean get() = clock.nowMs < playsUntilMs

    override fun ring() = Unit

    override fun greeting(opening: Opening): Greeting = Greeting(OttoLine.Recorded(FakeSpeechOut.pickup), followUp = null)

    override fun introduction(opening: Opening): Greeting = Greeting(OttoLine.Recorded(FakeSpeechOut.intro), followUp = null)

    override suspend fun say(line: OttoLine, onSpoken: (SpokenSentence) -> Unit, onStart: (heardIn: Duration) -> Unit) {
        onSpoken(hand(line.words.length))
        onStart(Duration.ZERO)
    }

    override suspend fun warmUp() = Unit

    override suspend fun speak(reply: Flow<ReplyText>, onSpoken: (SpokenSentence) -> Unit, guard: ToneGuard, asker: TurnAsker, heard: Deferred<FinalWords>?, userDone: suspend () -> Unit, onAudio: () -> Unit) {
        reply.collect { sentence ->
            for (chunk in sentence.words.chunked(GUESSED_AUDIO_CHUNK_CHARS)) {
                writing = true
                try {
                    delay(chunk.length * LOG_FITTED_TTS_MS_PER_CHAR)
                } finally {
                    writing = false
                }
                onSpoken(hand(chunk.length))
                onAudio()
            }
        }
    }

    override fun apologise(asker: TurnAsker) = Unit

    override fun stillThere(): OttoLine = OttoLine.Recorded(FakeSpeechOut.stillThere)

    override fun goodbye(goodbye: Goodbye): List<OttoLine> = emptyList()

    override suspend fun finishPlaying() = delay(maxOf(0L, playsUntilMs - clock.nowMs))

    override fun lower(on: Boolean) = Unit

    override fun stop() {
        playsUntilMs = 0L
        queued.forEach(SpokenSentence::stop)
        queued.clear()
    }

    private fun hand(chars: Int): SpokenSentence {
        val nowMs = clock.nowMs
        val now = clock.source.markNow()
        val startsAtMs = maxOf(nowMs, playsUntilMs)
        playsUntilMs = startsAtMs + chars * PLAY_MS_PER_CHAR
        handedAtMs += nowMs
        queued.removeAll { it.heard }
        return SpokenSentence(chars, now + (startsAtMs - nowMs).milliseconds, now + (playsUntilMs - nowMs).milliseconds).also { queued += it }
    }

    private companion object {
        const val LOG_FITTED_TTS_MS_PER_CHAR = 12L
        const val GUESSED_AUDIO_CHUNK_CHARS = 8
        const val PLAY_MS_PER_CHAR = 65L
    }
}
