package app.otto.voice.onnx

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest

class SileroVoiceActivityGoldenTest {
    @Test
    fun eachWindowGetsTheSpeechProbabilityThePythonReferenceGives() = runTest {
        TurnGolden.session(TurnModels.SILERO, TurnModels.SILERO_THREADS).use { session ->
            val vad = SileroVoiceActivity(CompletableDeferred(session))
            val windows = TurnGolden.windows("short")
            TurnGolden.sileroShort().forEachIndexed { i, expected ->
                assertEquals(expected, vad.speechProbability(windows[i]), 1e-3f, "window $i")
            }
        }
    }
}
