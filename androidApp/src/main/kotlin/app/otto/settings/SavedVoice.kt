package app.otto.settings

import android.content.SharedPreferences
import app.otto.voice.PickedVoice

class SavedVoice(private val prefs: SharedPreferences) : PickedVoice {
    override fun read(): String? = prefs.getString(KEY, null)

    override fun keep(key: String) = prefs.edit().putString(KEY, key).apply()

    private companion object {
        const val KEY = "voice"
    }
}
