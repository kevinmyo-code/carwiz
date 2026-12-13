package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MicWindowsTest {
    private fun windowsFrom(rateHz: Int, seconds: Int, level: Float = 0.5f): List<AudioWindow> {
        val mic = MicWindows(rateHz)
        val oneTenth = FloatArray(rateHz / 10) { level }
        return (1..seconds * 10).flatMap { mic.feed(oneTenth) }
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

    private companion object {
        const val HALF_SCALE: Short = 16_384
    }
}
