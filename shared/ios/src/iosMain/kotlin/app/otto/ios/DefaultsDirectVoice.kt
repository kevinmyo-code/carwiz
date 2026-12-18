package app.otto.ios

import platform.Foundation.NSUserDefaults

internal class DefaultsDirectVoice(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    val on: Boolean get() = defaults.boolForKey(KEY)

    fun choose(on: Boolean) = defaults.setBool(on, forKey = KEY)

    private companion object {
        const val KEY = "direct_voice"
    }
}
