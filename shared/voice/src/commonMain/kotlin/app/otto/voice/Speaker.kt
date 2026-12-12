package app.otto.voice

interface Speaker {
    val playing: Boolean

    fun play(clip: Clip)

    fun play(audio: ReplyAudio)

    fun stop()
}
