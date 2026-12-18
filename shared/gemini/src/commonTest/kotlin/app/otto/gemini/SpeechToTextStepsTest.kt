package app.otto.gemini

import app.otto.voice.AudioWindow
import app.otto.voice.SpeechToTextStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SpeechToTextStepsTest {
    private val sockets = FakeLiveSockets()
    private val steps = mutableListOf<SpeechToTextStep>()

    @Test
    fun eachTranscriptAfterTheEndIsAStepAndTheFinalWordsCloseTheTail() = runTest {
        val speechToText = GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource) {}
        speechToText.send(window())
        socket().hear("setup-complete")
        socket().hear("interim")
        val words = async { speechToText.finishTurn(steps = steps::add) }
        runCurrent()
        assertEquals(listOf<SpeechToTextStep>(SpeechToTextStep.EndSent), steps)
        listOf("interim", "interim-after-final", "final-first", "final-last", "turn-complete").forEach(socket()::hear)
        assertEquals("What does P0301 mean?", words.await())
        assertEquals(
            listOf(
                SpeechToTextStep.EndSent,
                SpeechToTextStep.Interim(1),
                SpeechToTextStep.Interim(2),
                SpeechToTextStep.FinalPiece(15),
                SpeechToTextStep.FinalPiece(7),
                SpeechToTextStep.Final(21),
            ),
            steps,
        )
    }

    @Test
    fun theWordsAfterTheEndArePassedOnUntilTheTurnCompletes() = runTest {
        val speechToText = GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource) {}
        val soFar = mutableListOf<String>()
        speechToText.send(window())
        socket().hear("setup-complete")
        val words = async { speechToText.finishTurn(soFar::add) {} }
        runCurrent()
        listOf("final-first", "final-last", "turn-complete").forEach(socket()::hear)
        assertEquals("What does P0301 mean?", words.await())
        assertEquals(listOf("What does P0301", "What does P0301 mean?"), soFar)
    }

    @Test
    fun wordsThatCompleteTheTurnInTheSameMessageAreNotPassedOnEarly() = runTest {
        val speechToText = GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource) {}
        val soFar = mutableListOf<String>()
        speechToText.send(window())
        socket().hear("setup-complete")
        val words = async { speechToText.finishTurn(soFar::add) {} }
        runCurrent()
        socket().hear("final-and-complete")
        assertEquals("Is it safe to drive?", words.await())
        assertEquals(emptyList(), soFar)
    }

    @Test
    fun aTurnThatEndsBeforeTheSetupSendsItsEndOnlyOnceSetUp() = runTest {
        val speechToText = GeminiSpeechToText(sockets, backgroundScope, testScheduler.timeSource) {}
        speechToText.send(window())
        val words = async { speechToText.finishTurn(steps = steps::add) }
        runCurrent()
        assertEquals(emptyList(), steps)
        socket().hear("setup-complete")
        assertEquals(listOf<SpeechToTextStep>(SpeechToTextStep.EndSent), steps)
        socket().hear("final-and-complete")
        socket().hear("turn-complete")
        words.await()
        assertEquals(listOf(SpeechToTextStep.EndSent, SpeechToTextStep.FinalPiece(20), SpeechToTextStep.Final(20)), steps)
    }

    private fun socket() = sockets.opened.first()

    private fun window() = AudioWindow(ShortArray(AudioWindow.SAMPLES), TimeSource.Monotonic.markNow())
}
