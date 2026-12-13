package app.otto.voice

import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudioTrackSpeakerEndTest {
    private var nowMs = 0L
    private val log = mutableListOf<String>()
    private val tracks = mutableListOf<PresentingTrack>()
    private val halfASecond = ShortArray(ReplyAudio.SAMPLE_RATE_HZ / 2)
    private val frames = halfASecond.size.toLong()
    private val speaker = AudioTrackSpeaker(
        { halfASecond },
        { log += it },
        now = { nowMs },
        writer = Executor(Runnable::run),
        openTrack = { PresentingTrack().also { tracks += it } },
    )

    private val ends get() = log.filter { it.startsWith("playback_end") }

    @Test
    fun ottoPlaysUntilTheTrackHasPresentedHisLastFrameEvenPastTheEstimate() {
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 700
        tracks.single().presented = frames - 1
        assertTrue(speaker.playing)
        tracks.single().presented = frames
        assertFalse(speaker.playing)
        assertEquals(listOf("playback_end source=timestamp"), ends)
    }

    @Test
    fun aReplyQueuedBehindAnotherPlaysUntilTheTrackHasPresentedBoth() {
        speaker.play(Clip("pickup_1", "Otto here!"))
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 1_100
        tracks.single().presented = frames
        assertTrue(speaker.playing)
        tracks.single().presented = 2 * frames
        assertFalse(speaker.playing)
    }

    @Test
    fun withNoTimestampThePlaybackHeadTellsWhenOttoStops() {
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 700
        tracks.single().head = halfASecond.size - 1
        assertTrue(speaker.playing)
        tracks.single().head = halfASecond.size
        assertFalse(speaker.playing)
        assertEquals(listOf("playback_end source=head"), ends)
    }

    @Test
    fun beforeTheTrackOpensTheEstimateTellsWhenOttoStops() {
        val waiting = AudioTrackSpeaker({ halfASecond }, { log += it }, now = { nowMs }, writer = Executor {}, openTrack = { PresentingTrack() })
        waiting.play(ReplyAudio(halfASecond))
        nowMs = 499
        assertTrue(waiting.playing)
        nowMs = 500
        assertFalse(waiting.playing)
        assertEquals(listOf("playback_end source=estimate"), ends)
    }

    @Test
    fun aTrackThatNeverReportsHisLastFrameStopsCountingAsPlayingASecondAfterTheEstimate() {
        speaker.play(ReplyAudio(halfASecond))
        tracks.single().presented = frames - 1
        nowMs = 1_499
        assertTrue(speaker.playing)
        nowMs = 1_500
        assertFalse(speaker.playing)
        assertEquals(listOf("playback_end source=late_limit"), ends)
    }

    @Test
    fun theSourceIsLoggedOnlyForTheFirstEndOfTheCall() {
        speaker.play(ReplyAudio(halfASecond))
        tracks.single().presented = frames
        assertFalse(speaker.playing)
        speaker.play(ReplyAudio(halfASecond))
        tracks.single().presented = null
        tracks.single().head = 2 * halfASecond.size
        assertFalse(speaker.playing)
        assertEquals(listOf("playback_end source=timestamp"), ends)
    }

    @Test
    fun stoppingSilencesOttoAtOnceAndTheNextTrackCountsFromItsOwnStart() {
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 100
        tracks.last().presented = 0
        speaker.stop()
        assertFalse(speaker.playing)
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 200
        tracks.last().presented = 0
        assertTrue(speaker.playing)
        tracks.last().presented = frames
        assertFalse(speaker.playing)
        assertEquals(2, tracks.size)
    }
}
