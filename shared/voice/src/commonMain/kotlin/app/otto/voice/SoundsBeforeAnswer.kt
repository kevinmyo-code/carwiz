package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal class SoundsBeforeAnswer(private val speaker: Speaker, private val clips: ClipPicker, private val timer: TurnTimer) {
    private val answerSoFar = StringBuilder()
    private val firstText = CompletableDeferred<Unit>()
    private val textCame: Boolean get() = firstText.isCompleted
    private var fillerDue = true
    private var fillerPlayed = false
    private var opener: DoubledOpener? = null

    suspend fun play(heard: Deferred<FinalWords>?, userDone: suspend () -> Unit) {
        val started = timer.stopwatch()
        val words = withTimeoutOrNull(FILLER_AFTER_TURN_END) { heard?.await() }
        val said = words?.text
        val choice = said?.let(AckChoice::of)
        if (choice?.filler == false) {
            fillerDue = false
            return
        }
        if (words?.guessReady == true) withTimeoutOrNull(GUESS_TEXT_COMES_WITHIN) { firstText.await() }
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
        if (answerSoFar.isNotBlank() && opener?.mayBeAllOf(answerSoFar.toString()) != true) firstText.complete(Unit)
    }

    fun answerEnded() {
        firstText.complete(Unit)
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
        val GUESS_TEXT_COMES_WITHIN = 200.milliseconds
        val FILLER_AFTER_TURN_END = 1_500.milliseconds
        val SILENCE_AFTER_QUICK_SOUND = 1_000.milliseconds
    }
}
