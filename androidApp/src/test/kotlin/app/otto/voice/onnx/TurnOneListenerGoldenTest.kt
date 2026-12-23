package app.otto.voice.onnx

import app.otto.voice.turn.TurnModels
import app.otto.voice.turn.TurnOneListener
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest

class TurnOneListenerGoldenTest {
    @Test
    fun eachWindowOfEachTurnGetsTheScoreThePythonReferenceGives() = runTest {
        TurnGolden.session(TurnModels.TURN_ONE, TurnModels.TURN_ONE_THREADS).use { session ->
            val listener = TurnOneListener(CompletableDeferred(OrtTurnOneModel(session)))
            for (name in listOf("far_high", "far_low")) {
                val windows = TurnGolden.windows(name)
                listener.startTurn()
                TurnGolden.turnOne(name).forEachIndexed { i, expected ->
                    listener.hear(windows[i])
                    assertEquals(expected, listener.overScore(), CPU_ROUNDING, "$name window $i")
                }
            }
        }
    }

    private companion object {
        const val CPU_ROUNDING = 0.03f
    }
}
