package app.otto.ios

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSUserDefaults

internal class DefaultsRecallAlerts(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    private val chosen = MutableStateFlow(if (defaults.objectForKey(KEY) == null) ON_FOR_A_NEW_INSTALL else defaults.boolForKey(KEY))

    val on: StateFlow<Boolean> = chosen.asStateFlow()

    fun choose(on: Boolean) {
        defaults.setBool(on, forKey = KEY)
        chosen.value = on
    }

    private companion object {
        const val ON_FOR_A_NEW_INSTALL = true
        const val KEY = "recall_alerts"
    }
}
