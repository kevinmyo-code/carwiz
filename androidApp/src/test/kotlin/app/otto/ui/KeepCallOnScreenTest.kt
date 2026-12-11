package app.otto.ui

import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class KeepCallOnScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var left = 0

    @Test
    fun theScreenStaysOnOnlyWhileTheCallIsShown() {
        var shown by mutableStateOf(true)
        lateinit var view: View
        compose.setContent {
            view = LocalView.current
            if (shown) KeepCallOnScreen(onLeave = { left++ })
        }
        assertTrue(view.keepScreenOn)
        shown = false
        compose.waitForIdle()
        assertFalse(view.keepScreenOn)
    }

    @Test
    fun leavingTheAppEndsTheCall() {
        compose.setContent { KeepCallOnScreen(onLeave = { left++ }) }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        assertEquals(1, left)
    }

    @Test
    fun turningThePhoneKeepsTheCall() {
        compose.setContent { KeepCallOnScreen(onLeave = { left++ }) }
        compose.activityRule.scenario.recreate()
        assertEquals(0, left)
    }
}
