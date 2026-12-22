package app.otto.settings

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedRecallAlerts(private val prefs: SharedPreferences) {
    private val chosen = MutableStateFlow(prefs.getBoolean(KEY, NEW_INSTALL))

    val on: StateFlow<Boolean> = chosen.asStateFlow()

    fun choose(on: Boolean) {
        prefs.edit().putBoolean(KEY, on).apply()
        chosen.value = on
    }

    companion object {
        const val NEW_INSTALL = true
        private const val KEY = "recall_alerts"
    }
}
