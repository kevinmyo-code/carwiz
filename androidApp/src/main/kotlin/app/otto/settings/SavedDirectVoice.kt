package app.otto.settings

import android.content.SharedPreferences
import app.otto.voice.DirectBrain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedDirectVoice(private val prefs: SharedPreferences) {
    private val chosen = MutableStateFlow(prefs.getBoolean(KEY, NEW_INSTALL))
    private val chosenBrain = MutableStateFlow(DirectBrain.ofSaved(prefs.getString(BRAIN_KEY, null)))

    val on: StateFlow<Boolean> = chosen.asStateFlow()

    val brain: StateFlow<DirectBrain> = chosenBrain.asStateFlow()

    fun brainIfOn(): DirectBrain? = chosenBrain.value.takeIf { chosen.value }

    fun choose(on: Boolean) {
        prefs.edit().putBoolean(KEY, on).apply()
        chosen.value = on
    }

    fun choose(brain: DirectBrain) {
        prefs.edit().putString(BRAIN_KEY, brain.saved).apply()
        chosenBrain.value = brain
    }

    private companion object {
        const val NEW_INSTALL = false
        const val KEY = "direct_voice"
        const val BRAIN_KEY = "direct_voice_brain"
    }
}
