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
    fun everyTrackPlaysAt1_15xWithItsPitchKept() {
        speaker.play(ReplyAudio(halfASecond))
        assertEquals(1.05f, tracks.single().playbackParams.speed)
        assertEquals(1f, tracks.single().playbackParams.pitch)
    }

    @Test
    fun theTrackCountsPresentedFramesOfTheAudioNotOfTheSpedUpPlayback() {
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 434
        tracks.single().presented = (frames / Playback.SPEED).toLong()
        assertTrue(speaker.playing)
        tracks.single().presented = frames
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
        nowMs = 433
        assertTrue(waiting.playing)
        nowMs = 434
        assertFalse(waiting.playing)
        assertEquals(listOf("playback_end source=estimate"), ends)
    }

    @Test
    fun aTrackThatNeverReportsHisLastFrameStopsCountingAsPlayingASecondAfterTheEstimate() {
        speaker.play(ReplyAudio(halfASecond))
        tracks.single().presented = frames - 1
        nowMs = 1_433
        assertTrue(speaker.playing)
        nowMs = 1_434
        assertFalse(speaker.playing)
        assertEquals(listOf("playback_end source=late_limit"), ends)
    }

    @Test
    fun theSourceIsLoggedOnlyForTheFirstEndOfTheCall() {
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 500
        tracks.single().presented = frames
        assertFalse(speaker.playing)
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 1_000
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
        nowMs = 600
        tracks.last().presented = 0
        assertTrue(speaker.playing)
        tracks.last().presented = frames
        assertFalse(speaker.playing)
        assertEquals(2, tracks.size)
    }

    @Test
    fun aTrackThatPresentedEverythingEarlyStillPlaysUntilTheEstimate() {
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 433
        tracks.single().presented = frames
        assertTrue(speaker.playing)
        nowMs = 434
        assertFalse(speaker.playing)
        assertEquals(listOf("playback_end source=timestamp"), ends)
    }

    @Test
    fun aTrackThatEndedNormallyIsNotLoggedAsLateASecondLater() {
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 500
        tracks.single().presented = frames
        assertFalse(speaker.playing)
        nowMs = 1_600
        assertFalse(speaker.playing)
        assertEquals(listOf("playback_end source=timestamp"), ends)
    }

    @Test
    fun everyEndAtTheLateLimitIsLoggedOnce() {
        speaker.play(ReplyAudio(halfASecond))
        tracks.single().presented = 0
        nowMs = 1_500
        assertFalse(speaker.playing)
        assertFalse(speaker.playing)
        speaker.play(ReplyAudio(halfASecond))
        nowMs = 3_000
        assertFalse(speaker.playing)
        assertFalse(speaker.playing)
        assertEquals(List(2) { "playback_end source=late_limit" }, ends)
    }

    @Test
    fun aReplyWrittenBeforeTheStoppedTrackClosesGetsATrackOfItsOwn() {
        val tasks = mutableListOf<Runnable>()
        val racing = AudioTrackSpeaker(
            { halfASecond },
            { log += it },
            now = { nowMs },
            writer = Executor { tasks += it },
            openTrack = { PresentingTrack().also { tracks += it } },
        )
        racing.play(ReplyAudio(halfASecond))
        tasks.removeAt(0).run()
        racing.stop()
        racing.play(ReplyAudio(halfASecond))
        tasks.removeAt(1).run()
        tasks.removeAt(0).run()
        assertEquals(2, tracks.size)
        nowMs = 700
        tracks.last().presented = frames - 1
        assertTrue(racing.playing)
        tracks.last().presented = frames
        assertFalse(racing.playing)
    }
}
