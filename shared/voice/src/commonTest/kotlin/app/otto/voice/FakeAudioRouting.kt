package app.otto.voice

class FakeAudioRouting(private val missing: Set<AudioMode> = emptySet(), private val broken: Set<AudioMode> = emptySet()) : AudioRouting {
    val routed = mutableListOf<AudioMode?>()

    override fun route(mode: AudioMode): Boolean {
        routed += mode
        if (mode in broken) error("route $mode failed")
        return mode !in missing
    }

    override fun release() {
        routed += null
    }
}
