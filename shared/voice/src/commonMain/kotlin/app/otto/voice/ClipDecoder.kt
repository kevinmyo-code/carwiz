package app.otto.voice

class DecodedClip(val pcm: ShortArray, val rateHz: Int)

fun interface ClipDecoder {
    fun decode(file: String): DecodedClip
}
