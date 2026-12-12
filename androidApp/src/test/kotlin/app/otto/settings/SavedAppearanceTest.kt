package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedAppearanceTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Test
    fun aNewInstallStartsOnTheNewInstallChoice() {
        assertEquals(SavedAppearance.NEW_INSTALL, SavedAppearance(prefs).appearance.value)
    }

    @Test
    fun aChoiceSurvivesARestart() {
        SavedAppearance(prefs).choose(Appearance.Dark)
        assertEquals(Appearance.Dark, SavedAppearance(prefs).appearance.value)
    }

    @Test
    fun aChoiceShowsAtOnce() {
        val saved = SavedAppearance(prefs)
        saved.choose(Appearance.Light)
        assertEquals(Appearance.Light, saved.appearance.value)
    }

    @Test
    fun aSavedValueFromANewerBuildFallsBackToTheNewInstallChoice() {
        prefs.edit().putString("appearance", "sepia").commit()
        assertEquals(SavedAppearance.NEW_INSTALL, SavedAppearance(prefs).appearance.value)
    }

    @Test
    fun followSystemTakesThePhonesSetting() {
        assertTrue(Appearance.FollowSystem.isDark(systemDark = true))
        assertFalse(Appearance.FollowSystem.isDark(systemDark = false))
        assertTrue(Appearance.Dark.isDark(systemDark = false))
        assertFalse(Appearance.Light.isDark(systemDark = true))
    }
}
