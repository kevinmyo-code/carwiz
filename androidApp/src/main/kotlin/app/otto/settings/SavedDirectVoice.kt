package app.otto.settings

import android.content.SharedPreferences
import app.otto.voice.DirectStack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SavedDirectVoice(private val prefs: SharedPreferences) {
    private val chosen = MutableStateFlow(prefs.getBoolean(KEY, NEW_INSTALL))
    private val chosenStack = MutableStateFlow(DirectStack.ofSaved(prefs.getString(STACK_KEY, null)))

    val on: StateFlow<Boolean> = chosen.asStateFlow()

    val stack: StateFlow<DirectStack> = chosenStack.asStateFlow()

    fun stackIfOn(): DirectStack? = chosenStack.value.takeIf { chosen.value }

    fun choose(on: Boolean) {
        prefs.edit().putBoolean(KEY, on).apply()
        chosen.value = on
    }

    fun choose(stack: DirectStack) {
        prefs.edit().putString(STACK_KEY, stack.saved).apply()
        chosenStack.value = stack
    }

    private companion object {
        const val NEW_INSTALL = false
        const val KEY = "direct_voice"
        const val STACK_KEY = "direct_voice_brain"
    }
}
