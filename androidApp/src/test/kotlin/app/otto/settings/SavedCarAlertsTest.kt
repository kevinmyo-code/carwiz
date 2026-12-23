package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedCarAlertsTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Test
    fun aNewInstallGetsCarAlerts() {
        assertTrue(SavedCarAlerts(prefs).on.value)
    }

    @Test
    fun turningItOffSurvivesARestart() {
        SavedCarAlerts(prefs).choose(false)
        assertFalse(SavedCarAlerts(prefs).on.value)
    }

    @Test
    fun aChoiceShowsAtOnce() {
        val saved = SavedCarAlerts(prefs)
        saved.choose(false)
        assertFalse(saved.on.value)
        saved.choose(true)
        assertTrue(saved.on.value)
    }
}
