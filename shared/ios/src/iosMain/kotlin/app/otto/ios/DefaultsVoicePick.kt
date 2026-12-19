package app.otto.ios

import app.otto.voice.VoicePick
import platform.Foundation.NSUserDefaults

internal class DefaultsVoicePick(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    var pick: VoicePick = VoicePick.ofKey(defaults.stringForKey(KEY))
        private set

    fun choose(pick: VoicePick) {
        defaults.setObject(pick.key, forKey = KEY)
        this.pick = pick
    }

    private companion object {
        const val KEY = "voice_pick"
    }
}
