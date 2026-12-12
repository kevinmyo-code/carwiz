package app.otto

import androidx.test.core.app.ActivityScenario
import java.lang.ref.WeakReference
import kotlin.test.Test
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @Test
    fun turningThePhoneLetsTheOldScreenGo() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var before: WeakReference<MainActivity>
            scenario.onActivity { before = WeakReference(it) }
            scenario.recreate()
            scenario.onActivity { }
            repeat(5) {
                System.gc()
                Thread.sleep(20)
            }
            assertNull(before.get())
        }
    }
}
