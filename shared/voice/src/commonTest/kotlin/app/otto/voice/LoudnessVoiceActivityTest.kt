package app.otto.voice

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.test.runTest

class LoudnessVoiceActivityTest {
    private val activity = LoudnessVoiceActivity()

    private fun tone(peak: Int) = AudioWindow(ShortArray(AudioWindow.SAMPLES) { (peak * sin(2 * PI * 440 * it / AudioWindow.SAMPLE_RATE_HZ)).toInt().toShort() }, TimeSource.Monotonic.markNow())

    @Test
    fun silenceIsNotSpeech() = runTest {
        assertEquals(0f, activity.speechProbability(AudioWindow(ShortArray(AudioWindow.SAMPLES), TimeSource.Monotonic.markNow())))
    }

    @Test
    fun aRoomHumIsBelowTheStartOfSpeech() = runTest {
        assertTrue(activity.speechProbability(tone(peak = 30)) < EndOfTurnPolicy.END_PROB)
    }

    @Test
    fun aVoiceAtTalkingLevelIsSpeech() = runTest {
        assertEquals(1f, activity.speechProbability(tone(peak = 8_000)))
    }
}
