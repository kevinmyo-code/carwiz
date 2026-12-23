package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavedVoiceTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Test
    fun aNewInstallHasNoPickAndAPickSurvivesARestart() {
        assertNull(SavedVoice(prefs).read())
        SavedVoice(prefs).keep("singaporean")
        assertEquals("singaporean", SavedVoice(prefs).read())
    }
}
