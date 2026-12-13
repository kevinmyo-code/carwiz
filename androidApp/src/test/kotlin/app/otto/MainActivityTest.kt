package app.otto

import android.os.Looper
import androidx.test.core.app.ActivityScenario
import java.lang.ref.WeakReference
import kotlin.test.Test
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @Test
    fun turningThePhoneLetsTheOldScreenGo() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var before: WeakReference<MainActivity>
            scenario.onActivity { before = WeakReference(it) }
            scenario.recreate()
            shadowOf(Looper.getMainLooper()).idle()
            collectGarbage()
            assertNull(before.get())
        }
    }

    private fun collectGarbage() {
        val sentinel = WeakReference(Any())
        while (sentinel.get() != null) System.gc()
    }
}
