package app.otto.voice.onnx

import app.otto.voice.turn.WhisperLogMel
import app.otto.voice.turn.toUnitFloat
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class WhisperLogMelTest {
    @Test
    fun featuresMatchTheHuggingFaceExtractorForShortAndLongTurns() {
        for (name in listOf("short", "long")) {
            val audio = TurnGolden.pcm(name).map { it.toUnitFloat() }.toFloatArray()
            val expected = TurnGolden.features(name)
            val got = WhisperLogMel().extract(audio)
            val worst = expected.indices.maxOf { abs(expected[it] - got[it]) }
            assertTrue(worst < 2e-3f, "$name differs by $worst")
        }
    }
}
