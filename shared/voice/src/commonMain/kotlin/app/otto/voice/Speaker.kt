package app.otto.voice

import kotlin.time.Duration

interface Speaker {
    val playing: Boolean

    val untilQuiet: Duration

    fun play(clip: Clip)

    fun play(audio: ReplyAudio)

    fun volume(share: Float)

    fun stop()
}
