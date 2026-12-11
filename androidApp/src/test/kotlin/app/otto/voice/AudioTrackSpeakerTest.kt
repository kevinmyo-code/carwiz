package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudioTrackSpeakerTest {
    private var nowMs = 0L
    private val asked = mutableListOf<Clip>()
    private val halfASecond = ShortArray(ReplyAudio.SAMPLE_RATE_HZ / 2)
    private val speaker = AudioTrackSpeaker({ clip -> halfASecond.also { asked += clip } }, {}, now = { nowMs })

    @Test
    fun aClipPlaysForAsLongAsItsSound() {
        val pickup = Clip("pickup_1", "Otto here!")
        speaker.play(pickup)
        assertEquals(listOf(pickup), asked)
        nowMs = 499
        assertTrue(speaker.playing)
        nowMs = 500
        assertFalse(speaker.playing)
    }

    @Test
    fun replyAudioQueuesBehindWhatIsAlreadyPlaying() {
        speaker.play(Clip("pickup_1", "Otto here!"))
        nowMs = 250
        speaker.play(ReplyAudio(ShortArray(ReplyAudio.SAMPLE_RATE_HZ)))
        nowMs = 1_499
        assertTrue(speaker.playing)
        nowMs = 1_500
        assertFalse(speaker.playing)
    }

    @Test
    fun stoppingSilencesTheSpeakerAtOnce() {
        speaker.play(ReplyAudio(ShortArray(ReplyAudio.SAMPLE_RATE_HZ)))
        nowMs = 100
        speaker.stop()
        assertFalse(speaker.playing)
    }
}
