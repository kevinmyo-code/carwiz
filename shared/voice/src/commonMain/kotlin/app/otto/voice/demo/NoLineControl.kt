package app.otto.voice.demo

import app.otto.voice.AudioMode
import app.otto.voice.LineControl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object NoLineControl : LineControl {
    override val mode: StateFlow<AudioMode> = MutableStateFlow(AudioMode.ChatOnly)

    override fun switchTo(mode: AudioMode) = Unit

    override fun mute(on: Boolean) = Unit
}
