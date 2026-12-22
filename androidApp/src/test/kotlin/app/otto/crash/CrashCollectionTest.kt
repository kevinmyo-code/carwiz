package app.otto.crash

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.otto.TestOttoApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class CrashCollectingApp : TestOttoApplication() {
    val collected = mutableListOf<Boolean>()

    override fun crashCollection(): CrashCollection = CrashCollection(collected::add)
}

@RunWith(RobolectricTestRunner::class)
@Config(application = CrashCollectingApp::class)
class CrashCollectionTest {
    private val app = ApplicationProvider.getApplicationContext<CrashCollectingApp>()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test
    fun crashReportsFollowTheHelpImproveOttoSwitch() {
        idle()
        assertEquals(listOf(true), app.collected)
        app.savedHelpImprove.choose(false)
        idle()
        assertEquals(listOf(true, false), app.collected)
        app.savedHelpImprove.choose(true)
        idle()
        assertEquals(listOf(true, false, true), app.collected)
    }
}
