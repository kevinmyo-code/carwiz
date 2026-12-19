package app.otto.ios

import app.otto.voice.AiConsent
import platform.Foundation.NSUserDefaults

internal class DefaultsAiConsent(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    val agreed: Boolean get() = AiConsent.agreed(defaults.integerForKey(KEY).toInt())

    fun agree() = defaults.setInteger(AiConsent.VERSION.toLong(), forKey = KEY)

    private companion object {
        const val KEY = "ai_consent_version"
    }
}
