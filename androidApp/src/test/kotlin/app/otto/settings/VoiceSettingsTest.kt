package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.otto.voice.AppLook
import app.otto.voice.AppSwitch
import app.otto.voice.SettingChange
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VoiceSettingsTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)
    private val appearance = SavedAppearance(prefs)
    private val recallAlerts = SavedRecallAlerts(prefs)
    private val carAlerts = SavedCarAlerts(prefs)
    private val helpImprove = SavedHelpImprove(prefs)
    private val remembers = SavedRemembers(prefs)
    private val settings = VoiceSettings(appearance, recallAlerts, carAlerts, helpImprove, remembers)

    @Test
    fun eachSwitchChangesOnlyItsOwnSetting() {
        val states = mapOf(AppSwitch.RecallAlerts to recallAlerts.on, AppSwitch.CarAlerts to carAlerts.on, AppSwitch.HelpImprove to helpImprove.on, AppSwitch.Remembers to remembers.on)
        AppSwitch.entries.forEach { turned ->
            AppSwitch.entries.forEach { settings.choose(SettingChange.Switched(it, on = true)) }
            settings.choose(SettingChange.Switched(turned, on = false))
            assertEquals(states.keys.associateWith { it != turned }, states.mapValues { it.value.value })
        }
    }

    @Test
    fun eachLookIsTheOneSettingsShows() {
        val shown = AppLook.entries.associateWith {
            settings.choose(SettingChange.Look(it))
            appearance.appearance.value
        }
        assertEquals(mapOf(AppLook.System to Appearance.FollowSystem, AppLook.Dark to Appearance.Dark, AppLook.Light to Appearance.Light), shown)
    }
}
