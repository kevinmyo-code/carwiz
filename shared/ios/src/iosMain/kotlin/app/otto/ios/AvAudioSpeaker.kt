package app.otto.ios

import app.otto.voice.Clip
import app.otto.voice.ClipSounds
import app.otto.voice.ReplyAudio
import app.otto.voice.Speaker
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

internal class AvAudioSpeaker(private val graph: CallAudioGraph, private val sounds: ClipSounds) : Speaker {
    private val lock = SynchronizedObject()
    private var until: TimeSource.Monotonic.ValueTimeMark? = null

    override val playing: Boolean
        get() = synchronized(lock) { until?.hasNotPassedNow() == true }

    override val untilQuiet: Duration
        get() = synchronized(lock) { until?.let { maxOf(Duration.ZERO, -it.elapsedNow()) } ?: Duration.ZERO }

    override fun play(clip: Clip) = queue(sounds.pcm(clip))

    override fun play(audio: ReplyAudio) = queue(audio.pcm)

    override fun stop() {
        graph.player.stop()
        synchronized(lock) { until = null }
    }

    private fun queue(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        graph.start()
        graph.player.scheduleBuffer(graph.replyBuffer(pcm), completionHandler = null)
        if (!graph.player.playing) graph.player.play()
        val lasts = (pcm.size * MS_PER_SECOND / ReplyAudio.SAMPLE_RATE_HZ).milliseconds
        synchronized(lock) {
            val from = until?.takeIf { it.hasNotPassedNow() } ?: TimeSource.Monotonic.markNow()
            until = from + lasts
        }
    }

    private companion object {
        const val MS_PER_SECOND = 1_000L
    }
}
