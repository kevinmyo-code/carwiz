package app.otto.voice.onnx

import app.otto.voice.AudioWindow
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.AfterClass

class SmartTurnEndGoldenTest {
    private val model = SmartTurnEnd(CompletableDeferred(OrtSmartTurnModel(session)))

    private val firstCheckPause = List(6) { AudioWindow(ShortArray(AudioWindow.SAMPLES), TimeSource.Monotonic.markNow()) }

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

    companion object {
        private const val FINISHED = 0.5f
        private val session = TurnGolden.session(TurnModels.SMART_TURN, TurnModels.SMART_TURN_THREADS)

        @JvmStatic
        @AfterClass
        fun closeSession() = session.close()
    }
}
