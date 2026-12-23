package app.otto.voice

import kotlinx.coroutines.flow.StateFlow

interface LineControl {
    val mode: StateFlow<AudioMode>

    fun switchTo(mode: AudioMode)

    fun mute(on: Boolean)
}
