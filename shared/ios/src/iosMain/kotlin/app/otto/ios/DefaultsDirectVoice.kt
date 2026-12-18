package app.otto.ios

import app.otto.voice.DirectBrain
import platform.Foundation.NSUserDefaults

internal class DefaultsDirectVoice(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    val on: Boolean get() = defaults.boolForKey(KEY)

    val brain: DirectBrain get() = DirectBrain.ofSaved(defaults.stringForKey(BRAIN_KEY))

    fun brainIfOn(): DirectBrain? = brain.takeIf { on }

    fun choose(on: Boolean) = defaults.setBool(on, forKey = KEY)

    fun choose(brain: DirectBrain) = defaults.setObject(brain.saved, forKey = BRAIN_KEY)

    private companion object {
        const val KEY = "direct_voice"
        const val BRAIN_KEY = "direct_voice_brain"
    }
}
