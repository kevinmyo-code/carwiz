package app.otto.settings

import android.content.SharedPreferences
import app.otto.voice.StoredCallMemory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedRemembers(private val prefs: SharedPreferences) {
    private val chosen = MutableStateFlow(prefs.getBoolean(KEY, StoredCallMemory.ON_FOR_A_NEW_INSTALL))

    val on: StateFlow<Boolean> = chosen.asStateFlow()

    fun choose(on: Boolean) {
        prefs.edit().putBoolean(KEY, on).apply()
        chosen.value = on
    }

    companion object {
        private const val KEY = "remember_calls"
    }
}
