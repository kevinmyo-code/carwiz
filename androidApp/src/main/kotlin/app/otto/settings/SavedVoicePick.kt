package app.otto.settings

import android.content.SharedPreferences
import app.otto.voice.VoicePick
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedVoicePick(private val prefs: SharedPreferences) {
    private val chosen = MutableStateFlow(VoicePick.ofKey(prefs.getString(KEY, null)))

    val pick: StateFlow<VoicePick> = chosen.asStateFlow()

    fun choose(pick: VoicePick) {
        prefs.edit().putString(KEY, pick.key).apply()
        chosen.value = pick
    }

    private companion object {
        const val KEY = "voice_pick"
    }
}
