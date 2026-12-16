package app.otto.ios

import app.otto.voice.StoredCallMemory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSUserDefaults

internal class DefaultsRemembers(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    private val chosen = MutableStateFlow(if (defaults.objectForKey(KEY) == null) StoredCallMemory.ON_FOR_A_NEW_INSTALL else defaults.boolForKey(KEY))

    val on: StateFlow<Boolean> = chosen.asStateFlow()

    fun choose(on: Boolean) {
        defaults.setBool(on, forKey = KEY)
        chosen.value = on
    }

    private companion object {
        const val KEY = "remember_calls"
    }
}
