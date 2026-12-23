package app.otto.settings

import app.otto.voice.AppLook
import app.otto.voice.AppSwitch
import app.otto.voice.SettingChange
import app.otto.voice.VoiceSetting

class VoiceSettings(
    private val appearance: SavedAppearance,
    private val recallAlerts: SavedRecallAlerts,
    private val carAlerts: SavedCarAlerts,
    private val helpImprove: SavedHelpImprove,
    private val remembers: SavedRemembers,
    private val voice: VoiceSetting,
) {
    fun choose(change: SettingChange) = when (change) {
        is SettingChange.Look -> appearance.choose(change.look.appearance())
        is SettingChange.Voice -> voice.choose(change.voice)
        is SettingChange.Switched -> when (change.switch) {
            AppSwitch.RecallAlerts -> recallAlerts.choose(change.on)
            AppSwitch.CarAlerts -> carAlerts.choose(change.on)
            AppSwitch.HelpImprove -> helpImprove.choose(change.on)
            AppSwitch.Remembers -> remembers.choose(change.on)
        }
    }

    private fun AppLook.appearance(): Appearance = when (this) {
        AppLook.System -> Appearance.FollowSystem
        AppLook.Dark -> Appearance.Dark
        AppLook.Light -> Appearance.Light
    }
}
