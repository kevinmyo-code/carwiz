package app.otto.ios

import app.otto.voice.AppLook
import app.otto.voice.AppSwitch
import app.otto.voice.OttoVoice
import app.otto.voice.SettingChange

interface PhoneSettings {
    fun lookLikeThePhone()

    fun lookDark()

    fun lookLight()

    fun chooseRecallAlerts(on: Boolean)

    fun chooseCarAlerts(on: Boolean)

    fun chooseHelpImprove(on: Boolean)

    fun chooseRemembers(on: Boolean)

    fun chooseVoice(voice: OttoVoice)
}

class PhoneSettingsHand internal constructor() {
    private var settings: PhoneSettings? = null

    fun attach(settings: PhoneSettings) {
        this.settings = settings
    }

    internal fun choose(change: SettingChange) {
        val settings = checkNotNull(settings) { "the app gave its settings no hand before a call" }
        when (change) {
            is SettingChange.Look -> when (change.look) {
                AppLook.System -> settings.lookLikeThePhone()
                AppLook.Dark -> settings.lookDark()
                AppLook.Light -> settings.lookLight()
            }
            is SettingChange.Voice -> settings.chooseVoice(change.voice)
            is SettingChange.Switched -> when (change.switch) {
                AppSwitch.RecallAlerts -> settings.chooseRecallAlerts(change.on)
                AppSwitch.CarAlerts -> settings.chooseCarAlerts(change.on)
                AppSwitch.HelpImprove -> settings.chooseHelpImprove(change.on)
                AppSwitch.Remembers -> settings.chooseRemembers(change.on)
            }
        }
    }
}
