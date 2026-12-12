package app.otto.voice

class AudioWindow(val pcm: ShortArray) {
    companion object {
        const val SAMPLE_RATE_HZ = 16_000
        const val SAMPLES = 512
        const val MS = SAMPLES * 1_000 / SAMPLE_RATE_HZ
    }
}
