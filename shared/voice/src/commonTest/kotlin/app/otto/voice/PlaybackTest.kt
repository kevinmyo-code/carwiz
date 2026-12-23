package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class PlaybackTest {
    @Test
    fun ottoPlaysAtTheSpeedKevinRuled() {
        assertEquals(1.05f, Playback.SPEED)
    }

    @Test
    fun aSecondOfAudioPlaysInItsLengthOverTheSpeed() {
        assertEquals(952, Playback.lasts(ReplyAudio.SAMPLE_RATE_HZ).inWholeMilliseconds)
        assertEquals(476, Playback.lasts(ReplyAudio.SAMPLE_RATE_HZ / 2).inWholeMilliseconds)
        assertEquals(Duration.ZERO, Playback.lasts(0))
    }

    @Test
    fun aTimeHoldsTheSamplesThatPlayInItAndAnEndlessTimeHoldsAny() {
        assertEquals(25_200, Playback.samplesIn(1.seconds))
        assertEquals(756, Playback.samplesIn(30.milliseconds))
        assertEquals(0, Playback.samplesIn(Duration.ZERO))
        assertEquals(Int.MAX_VALUE, Playback.samplesIn(Duration.INFINITE))
    }
}
