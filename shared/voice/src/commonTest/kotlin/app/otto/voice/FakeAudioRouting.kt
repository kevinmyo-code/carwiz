package app.otto.voice

class FakeAudioRouting(private val missing: Set<AudioMode> = emptySet()) : AudioRouting {
    val routed = mutableListOf<AudioMode?>()

    override fun route(mode: AudioMode): Boolean {
        routed += mode
        return mode !in missing
    }

    override fun release() {
        routed += null
    }
}
