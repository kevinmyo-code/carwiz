package app.otto.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SpeechToTextFeed(private val speechToText: SpeechToText, private val timer: TurnTimer) {
    private val lock = Mutex()
    private val held = ArrayDeque<AudioWindow>()
    private var open = false
    private var holdingBack = false

    suspend fun heard(window: AudioWindow) = lock.withLock {
        if (open && !holdingBack) {
            speechToText.send(window)
        } else {
            held.addLast(window)
            if (held.size > TurnDetector.MAX_PRE_ROLL_WINDOWS) held.removeFirst()
        }
    }

    suspend fun userStarted(preRollWindows: Int) = lock.withLock {
        sendHeld(preRollWindows)
        open = true
    }

    suspend fun userPaused(ottoTalks: Boolean) = lock.withLock {
        if (!open) return@withLock
        speechToText.flushHeard()
        holdingBack = ottoTalks
    }

    suspend fun userKeptTalking() = lock.withLock {
        if (!open) return@withLock
        speechToText.heardMore()
        sendHeld(held.size)
    }

    suspend fun userFinished() = lock.withLock { open = false }

    suspend fun micCut() = lock.withLock { held.clear() }

    suspend fun finalText(overOtto: Boolean, soFar: (String) -> Unit = {}, interimSeen: () -> Boolean): String {
        val traced = timer.speechToTextSteps()
        val wordsAfterEnd = MutableStateFlow(false)
        val steps = { step: SpeechToTextStep ->
            if (step is SpeechToTextStep.Interim || step is SpeechToTextStep.FinalPiece) wordsAfterEnd.value = true
            traced(step)
        }
        val heardWords = { wordsAfterEnd.value || interimSeen() }
        awaitSetUp()
        val asked = timer.stopwatch()
        try {
            val words = timer.within(VendorWait.SpeechToTextFinal, VendorWait.SpeechToTextNoInterim, { overOtto || heardWords() }) {
                speechToText.finishTurn(soFar, steps)
            }
            if (words.isNotBlank()) return words
            timer.heardNoWords(asked)
            throw NoWordsHeard()
        } catch (missed: VendorTrouble) {
            if (heardWords()) throw missed
            throw NothingHeard(missed)
        }
    }

    private fun sendHeld(windows: Int) {
        held.takeLast(windows).forEach(speechToText::send)
        held.clear()
        holdingBack = false
    }

    private suspend fun awaitSetUp() {
        val waited = timer.stopwatch()
        try {
            timer.within(VendorWait.SpeechToTextSetUp) { speechToText.awaitSetUp() }
        } catch (late: VendorTimeout) {
            speechToText.close()
            throw late
        }
        timer.speechToTextSetUpWaited(waited)
    }
}
