package app.otto.graph

import app.otto.voice.OttoVoice
import app.otto.voice.PickedVoice
import app.otto.voice.VoiceSetting

internal class FakePickedVoice(private var key: String? = null) : PickedVoice {
    override fun read(): String? = key

    override fun keep(key: String) {
        this.key = key
    }
}

internal fun oneVoice() = VoiceSetting(FakePickedVoice(), setOf("US"), listOf(OttoVoice.Standard))
