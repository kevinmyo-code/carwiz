package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedAiConsentTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Test
    fun aNewInstallHasNotAgreed() {
        assertFalse(SavedAiConsent(prefs).agreed.value)
    }

    @Test
    fun agreeingShowsAtOnce() {
        val saved = SavedAiConsent(prefs)
        saved.agree()
        assertTrue(saved.agreed.value)
    }

    @Test
    fun agreeingSurvivesARestart() {
        SavedAiConsent(prefs).agree()
        assertTrue(SavedAiConsent(prefs).agreed.value)
    }
}
