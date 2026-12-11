package app.otto.voice

import kotlinx.coroutines.flow.Flow

class FakeSpeechOut(private val clock: TestClock) : SpeechOut {
    var pickedUpAtMs: Long? = null
        private set
    val spoken = mutableListOf<String>()
    val speakStartedAtMs = mutableListOf<Long>()
    val apologisedAtMs = mutableListOf<Long>()
    var stops = 0
        private set

    override val playing: Boolean get() = pickedUpAtMs?.let { clock.nowMs < it + PICKUP_CLIP_MS } ?: false

    override fun pickUp() {
        pickedUpAtMs = clock.nowMs
    }

    override suspend fun warmUp() = Unit

    override suspend fun speak(reply: Flow<String>, onAudio: () -> Unit) {
        speakStartedAtMs += clock.nowMs
        reply.collect {
            spoken += it
            onAudio()
        }
    }

    override fun apologise() {
        apologisedAtMs += clock.nowMs
    }

    override fun stop() {
        stops++
    }

    private companion object {
        const val PICKUP_CLIP_MS = 800L
    }
}
