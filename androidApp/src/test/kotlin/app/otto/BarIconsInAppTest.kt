package app.otto

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.otto.settings.Appearance
import app.otto.storage.forgetSharedPaths
import app.otto.ui.CallViewModel
import app.otto.voice.AudioMode
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp")
class BarIconsInAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    @BeforeTest
    fun readTheSharedPathsOfThisTest() = forgetSharedPaths()

    @AfterTest
    fun endTheCall() = app.graph.currentCall.close()

    private fun launch(): ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup().also {
        compose.waitUntil(WITHIN) { app.graph.garage.garage.value != null }
        compose.waitForIdle()
    }

    private fun ActivityController<MainActivity>.call() {
        compose.runOnUiThread { ViewModelProvider(get())[CallViewModel::class.java].start(AudioMode.ChatOnly) }
        compose.waitForIdle()
    }

    private fun hangUp() {
        compose.onNodeWithText("Hang up").performClick()
        compose.waitForIdle()
    }

    private fun choose(look: Appearance) {
        compose.runOnUiThread { app.savedAppearance.choose(look) }
        compose.waitForIdle()
    }

    private fun ActivityController<MainActivity>.assertBarIcons(dark: Boolean, where: String) {
        val bars = WindowCompat.getInsetsController(get().window, get().window.decorView)
        assertEquals(dark, bars.isAppearanceLightStatusBars, "dark status icons on $where")
        assertEquals(dark, bars.isAppearanceLightNavigationBars, "dark navigation icons on $where")
    }

    @Test
    fun theIconsFollowTheLookWithNoCall() {
        val activity = launch()
        activity.assertBarIcons(dark = true, "the light page")
        choose(Appearance.Dark)
        activity.assertBarIcons(dark = false, "the dark page")
    }

    @Test
    fun theIconsFollowALookTurnedDarkDuringACall() {
        val activity = launch()
        activity.call()
        activity.assertBarIcons(dark = false, "the call page")
        choose(Appearance.Dark)
        activity.assertBarIcons(dark = false, "the call page in dark")
        hangUp()
        activity.assertBarIcons(dark = false, "the dark page after the call")
    }

    @Test
    fun theIconsStayLightOnTheCallPageWhenTheLookTurnsLight() {
        app.savedAppearance.choose(Appearance.Dark)
        val activity = launch()
        activity.call()
        choose(Appearance.Light)
        activity.assertBarIcons(dark = false, "the call page in light")
        hangUp()
        activity.assertBarIcons(dark = true, "the light page after the call")
    }

    private companion object {
        const val WITHIN = 10_000L
    }
}
