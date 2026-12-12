package app.otto.voice

class ReplyAudio(val pcm: ShortArray) {
    companion object {
        const val SAMPLE_RATE_HZ = 24_000
    }
}
