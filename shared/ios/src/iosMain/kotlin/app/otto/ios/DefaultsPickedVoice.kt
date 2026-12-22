package app.otto.ios

import app.otto.voice.PickedVoice
import platform.Foundation.NSUserDefaults

internal class DefaultsPickedVoice(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : PickedVoice {
    override fun read(): String? = defaults.stringForKey(KEY)

    override fun keep(key: String) = defaults.setObject(key, forKey = KEY)

    private companion object {
        const val KEY = "voice"
    }
}
