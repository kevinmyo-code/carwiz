package app.otto.voice

object SpeakerRate {
    fun of(clip: DecodedClip, file: String): ShortArray {
        val target = ReplyAudio.SAMPLE_RATE_HZ
        check(clip.rateHz > 0 && clip.rateHz % target == 0) { "$file decodes at ${clip.rateHz} Hz, which the speaker's $target Hz does not divide" }
        val step = clip.rateHz / target
        return ShortArray(clip.pcm.size / step) { i -> ((0 until step).sumOf { clip.pcm[i * step + it].toInt() } / step).toShort() }
    }
}
