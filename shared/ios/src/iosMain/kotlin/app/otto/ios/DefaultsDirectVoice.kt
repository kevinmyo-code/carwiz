package app.otto.ios

import app.otto.voice.DirectStack
import platform.Foundation.NSUserDefaults

internal class DefaultsDirectVoice(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    val on: Boolean get() = defaults.boolForKey(KEY)

    val stack: DirectStack get() = DirectStack.ofSaved(defaults.stringForKey(STACK_KEY))

    fun stackIfOn(): DirectStack? = stack.takeIf { on }

    fun choose(on: Boolean) = defaults.setBool(on, forKey = KEY)

    fun choose(stack: DirectStack) = defaults.setObject(stack.saved, forKey = STACK_KEY)

    private companion object {
        const val KEY = "direct_voice"
        const val STACK_KEY = "direct_voice_brain"
    }
}
