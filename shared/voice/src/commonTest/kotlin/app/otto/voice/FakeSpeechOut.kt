package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

class FakeSpeechOut(
    private val clock: TestClock,
    private val sentenceAudio: Duration = Duration.ZERO,
    private val pickupStartsIn: Duration = Duration.ZERO,
    private val replyAudioPlays: Boolean = false,
    private val playingAfterFinishMs: Long = 0,
    private val failingSpeaks: Set<Int> = emptySet(),
) : SpeechOut {
    var pickedUpAtMs: Long? = null
        private set
    val spoken = mutableListOf<String>()
    val tones = mutableListOf<Tone>()
    val speakStartedAtMs = mutableListOf<Long>()
    val apologisedAtMs = mutableListOf<Long>()
    val apologisedTo = mutableListOf<TurnAsker>()
    val askers = mutableListOf<TurnAsker>()
    val goodbyes = mutableListOf<Goodbye>()
    val heards = mutableListOf<Deferred<FinalWords>?>()
    val played = mutableListOf<Played>()
    var stops = 0
        private set
    val stoppedAtMs = mutableListOf<Long>()
    val lowers = mutableListOf<Lower>()
    val lowered: Boolean get() = lowers.lastOrNull()?.on == true
    private var replyPlaysUntilMs = 0L

    private val audioEndsAtMs: Long get() = maxOf(pickedUpAtMs?.let { it + PICKUP_CLIP_MS } ?: 0L, replyPlaysUntilMs)

    var broken = false

    override val playing: Boolean
        get() {
            check(!broken) { "the speaker failed" }
            return clock.nowMs < audioEndsAtMs + (if (audioEndsAtMs > 0) playingAfterFinishMs else 0)
        }

    override fun ring() = Unit

    override fun greeting(opening: Opening): Greeting = Greeting(OttoLine.Recorded(pickup), followUp = null)

    override fun introduction(opening: Opening): Greeting = Greeting(OttoLine.Recorded(intro), followUp = null)

    override suspend fun say(line: OttoLine, onSpoken: (SpokenSentence) -> Unit, onStart: (heardIn: Duration) -> Unit) {
        pickedUpAtMs = clock.nowMs
        onSpoken(clock.source.markNow().let { now -> SpokenSentence(line.words.length, now + pickupStartsIn, now + pickupStartsIn) })
        onStart(Duration.ZERO)
    }

    var warmUps = 0
        private set

    override suspend fun warmUp() {
        warmUps++
    }

    override suspend fun speak(reply: Flow<ReplyText>, onSpoken: (SpokenSentence) -> Unit, guard: ToneGuard, asker: TurnAsker, heard: Deferred<FinalWords>?, userDone: suspend () -> Unit, onAudio: () -> Unit) {
        speakStartedAtMs += clock.nowMs
        askers += asker
        heards += heard
        if (speakStartedAtMs.lastIndex in failingSpeaks) throw VendorTimeout(VendorWait.TextToSpeechFirstAudio)
        reply.collect {
            spoken += it.words
            tones += it.tone
            val queuedFor = if (replyAudioPlays) maxOf(0L, replyPlaysUntilMs - clock.nowMs).milliseconds else Duration.ZERO
            val startsAtMs = clock.nowMs + queuedFor.inWholeMilliseconds
            played += Played(it.words, startsAtMs, startsAtMs + sentenceAudio.inWholeMilliseconds)
            onSpoken(clock.source.markNow().let { now -> SpokenSentence(it.words.length, now + queuedFor, now + queuedFor + sentenceAudio) })
            if (replyAudioPlays) replyPlaysUntilMs = maxOf(replyPlaysUntilMs, clock.nowMs) + sentenceAudio.inWholeMilliseconds
            onAudio()
        }
    }

    override fun apologise(asker: TurnAsker) {
        apologisedAtMs += clock.nowMs
        apologisedTo += asker
    }

    override fun stillThere(): OttoLine = OttoLine.Recorded(stillThere)

    override fun goodbye(goodbye: Goodbye): List<OttoLine> {
        goodbyes += goodbye
        return listOf(OttoLine.Recorded(if (goodbye == Goodbye.DailyLimit) limitLine else Clip("goodbye_${goodbye.wire}", "Goodbye, ${goodbye.wire}.")))
    }

    override suspend fun finishPlaying() = delay(maxOf(0L, audioEndsAtMs - clock.nowMs))

    override fun lower(on: Boolean) {
        if (on != lowered) lowers += Lower(clock.nowMs, on)
    }

    override fun stop() {
        stops++
        stoppedAtMs += clock.nowMs
        replyPlaysUntilMs = 0L
        val heard = played.filter { it.startMs < clock.nowMs }.map { it.copy(endMs = minOf(it.endMs, clock.nowMs)) }
        played.clear()
        played += heard
    }

    data class Played(val words: String, val startMs: Long, val endMs: Long)

    data class Lower(val atMs: Long, val on: Boolean)

    companion object {
        val pickup = Clip("pickup_1", "Otto here!")
        val intro = Clip("intro_1", SpokenGreetings.INTRODUCTION)
        val limitLine = Clip("limitreached_1", "Sorry, you've reached today's limit.")
        val stillThere = Clip("still_there_1", "Still there?")
        private const val PICKUP_CLIP_MS = 800L
    }
}
