package app.otto.voice.turn

import app.otto.voice.AudioWindow
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest

class TurnOneListenerTest {
    private val stepsAudio = mutableListOf<FloatArray>()

    private val countsItsSteps = TurnOneModel { audio, state ->
        stepsAudio += audio.copyOf()
        val stepsBefore = state.first()[0]
        TurnOneStep(FloatArray(TurnOneModel.FRAMES) { stepsBefore + it / 10f }, state.map { part -> FloatArray(part.size) { stepsBefore + 1 } })
    }

    private suspend fun listening() = TurnOneListener(CompletableDeferred(countsItsSteps)).also { assertTrue(it.startTurn()) }

    private suspend fun TurnOneListener.hearWindows(count: Int, sample: Short = 8_192) =
        repeat(count) { hear(AudioWindow(ShortArray(AudioWindow.SAMPLES) { sample }, TimeSource.Monotonic.markNow())) }

    @Test
    fun fiveWindowsMakeOneStepAndItsLastFrameIsTheScore() = runTest {
        val listener = listening()
        listener.hearWindows(5)
        assertEquals(0.7f, listener.overScore())
        listener.hearWindows(5)
        assertEquals(1.7f, listener.overScore())
        assertEquals(2, stepsAudio.size)
    }

    @Test
    fun betweenStepsTheScoreIsTheLastFrameThatHoldsOnlyHeardAudio() = runTest {
        for ((windows, frame) in listOf(1 to 0, 2 to 2, 3 to 3, 4 to 5)) {
            val listener = listening()
            listener.hearWindows(windows)
            assertEquals(frame / 10f, listener.overScore(), "after $windows windows")
        }
    }

    @Test
    fun scoringBetweenStepsPadsWithSilenceAndLeavesTheTurnWhereItWas() = runTest {
        val listener = listening()
        listener.hearWindows(7)
        assertEquals(1.2f, listener.overScore())
        assertEquals(1.2f, listener.overScore())
        val heard = 2 * AudioWindow.SAMPLES
        assertContentEquals(FloatArray(TurnOneModel.STEP_SAMPLES) { if (it < heard) 0.25f else 0f }, stepsAudio.last())
        listener.hearWindows(3)
        assertEquals(1.7f, listener.overScore())
        assertContentEquals(FloatArray(TurnOneModel.STEP_SAMPLES) { 0.25f }, stepsAudio.last())
    }

    @Test
    fun aNewTurnForgetsTheOneBefore() = runTest {
        val listener = listening()
        listener.hearWindows(8)
        listener.startTurn()
        assertEquals(0f, listener.overScore())
        listener.hearWindows(1, sample = 16_384)
        assertEquals(0f, listener.overScore())
        assertContentEquals(FloatArray(TurnOneModel.STEP_SAMPLES) { if (it < AudioWindow.SAMPLES) 0.5f else 0f }, stepsAudio.last())
    }

    @Test
    fun aTurnThatStartsWhileTheModelLoadsIsNotListenedTo() = runTest {
        val loading = CompletableDeferred<TurnOneModel>()
        val listener = TurnOneListener(loading)
        assertFalse(listener.startTurn())
        loading.complete(countsItsSteps)
        assertTrue(listener.startTurn())
    }

    @Test
    fun aModelThatFailedToLoadFailsTheListener() = runTest {
        class MissingModel : Exception()
        val failed = CompletableDeferred<TurnOneModel>().apply { completeExceptionally(MissingModel()) }
        assertFailsWith<MissingModel> { TurnOneListener(failed).startTurn() }
    }
}
