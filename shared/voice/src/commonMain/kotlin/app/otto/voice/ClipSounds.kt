package app.otto.voice

fun interface ClipSounds {
    fun pcm(clip: Clip): ShortArray
}
