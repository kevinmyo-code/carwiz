package app.otto.voice

import kotlinx.coroutines.flow.MutableStateFlow

class FakeLineControl(first: AudioMode = AudioMode.Handset, private val refused: Set<AudioMode> = emptySet()) : LineControl {
    override val mode = MutableStateFlow(first)
    val mutes = mutableListOf<Boolean>()

    override fun switchTo(mode: AudioMode) {
        if (mode !in refused) this.mode.value = mode
    }

    override fun mute(on: Boolean) {
        mutes += on
    }
}
