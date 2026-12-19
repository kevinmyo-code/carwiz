package app.otto.settings

import android.content.SharedPreferences
import app.otto.voice.AiConsent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedAiConsent(private val prefs: SharedPreferences) {
    private val given = MutableStateFlow(AiConsent.agreed(prefs.getInt(KEY, AiConsent.NEVER)))

    val agreed: StateFlow<Boolean> = given.asStateFlow()

    fun agree() {
        prefs.edit().putInt(KEY, AiConsent.VERSION).apply()
        given.value = true
    }

    private companion object {
        const val KEY = "ai_consent_version"
    }
}
