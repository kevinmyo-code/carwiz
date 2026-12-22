package app.otto.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

const val TEST_CODE = "TEST-CODE"
const val TEST_CODE_SHA256 = "c51fd0b24b0e48c5db2cf05afebdb7fcc97ae5de5933841e0e0ed1f0f654cfc7"

@RunWith(RobolectricTestRunner::class)
class SavedTrialLockTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("trial-test", Context.MODE_PRIVATE)

    private fun lock() = SavedTrialLock(prefs, TEST_CODE_SHA256)

    @Test
    fun aNewInstallIsLockedAndAWrongCodeKeepsItLocked() {
        val lock = lock()
        assertFalse(lock.open.value)
        assertFalse(lock.tryCode(""))
        assertFalse(lock.tryCode("TEST-CODES"))
        assertFalse(lock.open.value)
        assertFalse(lock().open.value)
    }

    @Test
    fun theCodeOpensItForGood() {
        val lock = lock()
        assertTrue(lock.tryCode(TEST_CODE))
        assertTrue(lock.open.value)
        assertTrue(lock().open.value)
    }

    @Test
    fun spacesHyphensAndCaseDoNotMatter() {
        assertTrue(lock().tryCode("  te st-co de "))
    }
}
