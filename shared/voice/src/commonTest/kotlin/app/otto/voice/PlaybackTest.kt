package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration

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
}
