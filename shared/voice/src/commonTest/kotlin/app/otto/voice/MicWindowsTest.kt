package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class MicWindowsTest {
    private fun windowsFrom(rateHz: Int, seconds: Int, level: Float = 0.5f): List<AudioWindow> {
        val mic = MicWindows(rateHz)
        val oneTenth = FloatArray(rateHz / 10) { level }
        return (1..seconds * 10).flatMap { mic.feed(oneTenth, TimeSource.Monotonic.markNow()) }
    }

    @Test
    fun anyMicRateComesOutAt16kHzInFullWindows() {
        for (rate in listOf(8_000, 16_000, 44_100, 48_000)) {
            val samples = windowsFrom(rate, seconds = 2).sumOf { it.pcm.size }
            assertTrue(samples in 32_000 - AudioWindow.SAMPLES..32_000, "rate $rate gave $samples samples")
        }
    }

    @Test
    fun aSteadyLevelKeepsItsLoudness() {
        val pcm = windowsFrom(48_000, seconds = 1).flatMap { it.pcm.asList() }
        assertEquals(setOf(HALF_SCALE), pcm.toSet())
    }

    @Test
    fun aLevelPastFullScaleIsClipped() {
        val pcm = windowsFrom(16_000, seconds = 1, level = 3f).flatMap { it.pcm.asList() }
        assertEquals(setOf(Short.MAX_VALUE), pcm.toSet())
    }

    @Test
    fun eachWindowFromOneBatchIsStampedWithWhenItsLastSampleWasHeard() {
        val heardAt = TimeSource.Monotonic.markNow()
        val windows = MicWindows(AudioWindow.SAMPLE_RATE_HZ).feed(FloatArray(4 * AudioWindow.SAMPLES), heardAt)
        assertEquals(listOf(96, 64, 32, 0).map { it.milliseconds }, windows.map { heardAt - it.capturedAt })
    }

    private companion object {
        const val HALF_SCALE: Short = 16_384
    }

    @Test
    fun anInputWithNoRateOrNoChannelsGivesNoWindows() {
        assertNull(MicWindows.forInput(rateHz = 0, channels = 1))
        assertNull(MicWindows.forInput(rateHz = 48_000, channels = 0))
        assertNotNull(MicWindows.forInput(rateHz = 48_000, channels = 1))
    }
}
