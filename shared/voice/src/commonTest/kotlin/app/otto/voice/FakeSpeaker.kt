package app.otto.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class FakeSpeaker(private val clock: TestClock, private val audioMs: Long = 500) : Speaker {
    data class Played(val atMs: Long, val what: String, val heardAtMs: Long)

    data class Volume(val atMs: Long, val share: Float)

    val played = mutableListOf<Played>()
    val audio = mutableListOf<ReplyAudio>()
    val volumes = mutableListOf<Volume>()
    val stoppedAtMs = mutableListOf<Long>()
    private var busyUntil = 0L

    override val playing: Boolean get() = clock.nowMs < busyUntil

    override val untilQuiet: Duration get() = maxOf(0L, busyUntil - clock.nowMs).milliseconds

    override fun play(clip: Clip) = start(clip.id, CLIP_MS)

    override fun play(audio: ReplyAudio) {
        this.audio += audio
        start("audio", lengthMs(audio))
    }

    override fun volume(share: Float) {
        volumes += Volume(clock.nowMs, share)
    }

    override fun stop() {
        if (playing) stoppedAtMs += clock.nowMs
        busyUntil = clock.nowMs
    }

    private fun start(what: String, ms: Long) {
        val heardAtMs = maxOf(busyUntil, clock.nowMs)
        played += Played(clock.nowMs, what, heardAtMs)
        busyUntil = heardAtMs + ms
    }

    private fun lengthMs(audio: ReplyAudio): Long =
        if (audio.pcm.isEmpty()) audioMs else Playback.lasts(audio.pcm.size).inWholeMilliseconds

    private companion object {
        const val CLIP_MS = 800L
    }
}
