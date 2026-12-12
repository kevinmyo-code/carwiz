package app.otto.voice

interface AudioRouting {
    fun route(mode: AudioMode): Boolean

    fun release()
}
