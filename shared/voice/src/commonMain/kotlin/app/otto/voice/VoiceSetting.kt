package app.otto.voice

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VoiceSetting(private val saved: PickedVoice, regions: Set<String>, private val ready: List<OttoVoice>) {
    private val current = MutableStateFlow(wanted(regions).takeIf { it in ready } ?: OttoVoice.Standard)

    val voice: StateFlow<OttoVoice> = current.asStateFlow()

    val offered: List<OttoVoice> = if (ready.size > 1) ready else emptyList()

    fun choose(voice: OttoVoice) {
        require(voice in ready) { "the ${voice.key} voice is not ready" }
        saved.keep(voice.key)
        current.value = voice
    }

    private fun wanted(regions: Set<String>): OttoVoice = saved.read()?.let(OttoVoice::ofKey) ?: OttoVoice.startingIn(regions)
}
