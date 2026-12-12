package app.otto.settings

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedAppearance(private val prefs: SharedPreferences) {
    private val chosen = MutableStateFlow(prefs.getString(KEY, null)?.let(Appearance::ofKey) ?: NEW_INSTALL)

    val appearance: StateFlow<Appearance> = chosen.asStateFlow()

    fun choose(appearance: Appearance) {
        check(prefs.edit().putString(KEY, appearance.key).commit()) { "the appearance could not be saved" }
        chosen.value = appearance
    }

    companion object {
        val NEW_INSTALL = Appearance.FollowSystem
        private const val KEY = "appearance"
    }
}
