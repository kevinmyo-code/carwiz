package app.otto.voice.onnx

import app.otto.voice.AudioWindow
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SmartTurnEndTest {
    private val model = SmartTurnEnd(TurnGolden.session(TurnModels.SMART_TURN, TurnModels.SMART_TURN_THREADS))

    private val firstCheckPause = List(6) { AudioWindow(ShortArray(AudioWindow.SAMPLES)) }

    @Test
    fun aFallingPhraseThatTrailsIntoRoomToneScoresFinished() = runTest {
        val score = model.finishedScore(TurnGolden.windows("far_high") + firstCheckPause)
        assertTrue(score >= FINISHED, "scored $score")
    }

    @Test
    fun aPauseInTheMiddleOfASyllableScoresUnfinished() = runTest {
        val score = model.finishedScore(TurnGolden.windows("far_low") + firstCheckPause)
        assertTrue(score < FINISHED, "scored $score")
    }

    private companion object {
        const val FINISHED = 0.5f
    }
}
