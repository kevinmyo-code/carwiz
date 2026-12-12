package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedHelpImproveTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Test
    fun aNewInstallHelpsImproveOtto() {
        assertTrue(SavedHelpImprove(prefs).on.value)
    }

    @Test
    fun turningItOffSurvivesARestart() {
        SavedHelpImprove(prefs).choose(false)
        assertFalse(SavedHelpImprove(prefs).on.value)
    }

    @Test
    fun aChoiceShowsAtOnce() {
        val saved = SavedHelpImprove(prefs)
        saved.choose(false)
        assertFalse(saved.on.value)
        saved.choose(true)
        assertTrue(saved.on.value)
    }
}
