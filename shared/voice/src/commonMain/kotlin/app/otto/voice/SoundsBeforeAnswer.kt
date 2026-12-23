package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal class SoundsBeforeAnswer(private val speaker: Speaker, private val clips: ClipPicker, private val timer: TurnTimer) {
    private val answerSoFar = StringBuilder()
    private var textCame = false
    private var fillerDue = true
    private var fillerPlayed = false
    private var opener: DoubledOpener? = null

    suspend fun play(heard: Deferred<String>?, userDone: suspend () -> Unit) {
        val started = timer.stopwatch()
        val said = withTimeoutOrNull(FILLER_AFTER_TURN_END) { heard?.await() }
        val choice = said?.let(AckChoice::of)
        if (choice?.filler == false) {
            fillerDue = false
            return
        }
        val quickSound = if (said == null || choice == null || textCame) null else clips.quickSound(choice.sounds, said)
        if (quickSound == null) {
            delay(FILLER_AFTER_TURN_END - started.elapsedNow())
        } else {
            opener = DoubledOpener(quickSound)
            speaker.play(quickSound.clip)
            timer.ackPlayed(quickSound.kind)
            delay(speaker.untilQuiet + SILENCE_AFTER_QUICK_SOUND)
        }
        userDone()
        if (textCame) skipFiller(FillerSkip.FirstText) else playFiller(started)
    }

    fun answerWritten(words: String) {
        if (textCame) return
        answerSoFar.append(words)
        textCame = answerSoFar.isNotBlank() && opener?.mayBeAllOf(answerSoFar.toString()) != true
    }

    fun answerEnded() {
        textCame = true
    }

    fun answerAudioCame() {
        if (fillerDue) skipFiller(FillerSkip.FirstAudio)
    }

    fun leftToSay(sentence: String): String =
        if (fillerPlayed && sentence in OttoBrief.CHECKING_THE_CAR) "" else opener?.cutFrom(sentence) ?: sentence

    private fun playFiller(started: TimeMark) {
        fillerDue = false
        fillerPlayed = true
        speaker.play(clips.next(ClipKind.Filler))
        timer.fillerPlayed(started)
    }

    private fun skipFiller(reason: FillerSkip) {
        fillerDue = false
        timer.fillerSkipped(reason)
    }

    companion object {
        val FILLER_AFTER_TURN_END = 1_500.milliseconds
        val SILENCE_AFTER_QUICK_SOUND = 1_000.milliseconds
    }
}
