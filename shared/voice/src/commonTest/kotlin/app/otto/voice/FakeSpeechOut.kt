package app.otto.voice

import kotlinx.coroutines.flow.Flow

class FakeSpeechOut(private val clock: TestClock) : SpeechOut {
    var pickedUpAtMs: Long? = null
        private set
    val spoken = mutableListOf<String>()
    var stops = 0
        private set

    override var playing: Boolean = false

    override fun pickUp() {
        pickedUpAtMs = clock.nowMs
    }

    override suspend fun warmUp() = Unit

    override suspend fun speak(reply: Flow<String>, onAudio: () -> Unit) {
        reply.collect {
            spoken += it
            onAudio()
        }
    }

    override fun stop() {
        stops++
    }
}
