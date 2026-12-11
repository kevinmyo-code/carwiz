package app.otto.voice

class FakeSpeaker(private val clock: TestClock, private val audioMs: Long = 500) : Speaker {
    data class Played(val atMs: Long, val what: String)

    val played = mutableListOf<Played>()
    private var busyUntil = 0L

    override val playing: Boolean get() = clock.nowMs < busyUntil

    override fun play(clip: Clip) = start(clip.name, CLIP_MS)

    override fun play(audio: ReplyAudio) = start("audio", audioMs)

    override fun stop() {
        busyUntil = clock.nowMs
    }

    private fun start(what: String, ms: Long) {
        played += Played(clock.nowMs, what)
        busyUntil = maxOf(busyUntil, clock.nowMs) + ms
    }

    private companion object {
        const val CLIP_MS = 800L
    }
}
