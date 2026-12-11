package app.otto.voice

class FakeAudioRouting : AudioRouting {
    val routed = mutableListOf<AudioMode?>()

    override fun route(mode: AudioMode) {
        routed += mode
    }

    override fun release() {
        routed += null
    }
}
