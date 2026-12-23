package app.otto.voice

import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AudioTrackSpeakerVolumeTest {
    private val reply = ReplyAudio(ShortArray(ReplyAudio.SAMPLE_RATE_HZ / 2))
    private val tracks = mutableListOf<PresentingTrack>()

    private fun speaker(writer: Executor = Executor(Runnable::run)) =
        AudioTrackSpeaker({ reply.pcm }, {}, now = { 0L }, writer = writer, openTrack = { PresentingTrack().also { tracks += it } })

    @Test
    fun audioAlreadyQueuedGetsLowerAndComesBackUp() {
        val speaker = speaker()
        speaker.play(reply)
        speaker.volume(0.5f)
        speaker.volume(1f)
        assertEquals(listOf(1f, 0.5f, 1f), tracks.single().volumes)
    }

    @Test
    fun aVolumeSetWhileNothingPlaysHoldsForTheTrackOpenedNext() {
        val speaker = speaker()
        speaker.volume(0.5f)
        speaker.play(reply)
        assertEquals(listOf(0.5f), tracks.single().volumes)
    }

    @Test
    fun aClosedTrackKeepsItsVolumeAndTheNextOneTakesTheNewOne() {
        val speaker = speaker()
        speaker.play(reply)
        speaker.volume(0.5f)
        speaker.stop()
        speaker.volume(1f)
        speaker.play(reply)
        assertEquals(listOf(listOf(1f, 0.5f), listOf(1f)), tracks.map { it.volumes })
    }

    @Test
    fun aStoppedTrackThatHasNotClosedYetDoesNotGetLouder() {
        val tasks = ArrayDeque<Runnable>()
        val speaker = speaker(writer = Executor { tasks += it })
        speaker.volume(0.5f)
        speaker.play(reply)
        tasks.removeFirst().run()
        speaker.stop()
        speaker.volume(1f)
        tasks.removeFirst().run()
        assertEquals(listOf(0.5f), tracks.single().volumes)
    }
}
