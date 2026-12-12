package app.otto

import android.Manifest
import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.otto.background.BackgroundWork
import app.otto.garage.CarId
import app.otto.settings.Appearance
import app.otto.theme.OttoColors
import app.otto.ui.assertCorner
import app.otto.ui.screen
import app.otto.ui.CallViewModel
import app.otto.voice.AudioMode
import app.otto.voice.MIC_PERMISSION
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.android.controller.ActivityController

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OttoAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    private fun launch(): ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup().also { compose.waitForIdle() }

    private fun ActivityController<MainActivity>.calls() = ViewModelProvider(get())[CallViewModel::class.java]

    private fun ActivityController<MainActivity>.callHiddenBehindTheGarage(): CallViewModel = calls().also {
        compose.runOnUiThread { it.start(AudioMode.ChatOnly) }
        compose.runOnUiThread { it.hide() }
        compose.waitForIdle()
    }

    private fun endTheCall() {
        compose.runOnUiThread { app.currentCall.end() }
        compose.waitForIdle()
    }

    private fun ActivityController<MainActivity>.tapTheNotification() {
        compose.runOnUiThread { newIntent(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
        compose.waitForIdle()
    }

    @Test
    fun aLiveCallBehindTheGarageShowsTheCallBarWhichReturnsToTheCall() {
        launch().callHiddenBehindTheGarage()
        compose.onNodeWithText(CALL_BAR).performClick()
        compose.onNodeWithText(HANG_UP).assertExists()
        compose.onNodeWithText(CALL_BAR).assertDoesNotExist()
        app.currentCall.close()
    }

    @Test
    fun anEndedCallShowsNoCallBar() {
        launch().callHiddenBehindTheGarage()
        endTheCall()
        compose.onNodeWithText(CALL_BAR).assertDoesNotExist()
        compose.onNodeWithText(GARAGE).assertExists()
    }

    @Test
    fun tappingTheNotificationDuringACallOpensTheCallScreen() {
        val activity = launch()
        activity.callHiddenBehindTheGarage()
        activity.tapTheNotification()
        compose.onNodeWithText(HANG_UP).assertExists()
        app.currentCall.close()
    }

    @Test
    fun tappingTheNotificationAfterTheCallEndedKeepsTheGarage() {
        val activity = launch()
        activity.callHiddenBehindTheGarage()
        endTheCall()
        activity.tapTheNotification()
        compose.onNodeWithText(GARAGE).assertExists()
        compose.onNodeWithText(CLOSE).assertDoesNotExist()
    }

    @Test
    fun aForegroundStartAndroidRefusedShowsANotice() {
        launch()
        compose.runOnUiThread { app.background.refusal.tryTwice(BackgroundWork(AudioMode.Speaker, watching = null), "background service") { throw IllegalStateException("not allowed") } }
        compose.onNodeWithText(BACKGROUND_REFUSED, substring = true).assertExists()
    }

    @Test
    fun theLinkMayRunOnlyWhileTheAppIsOnScreenOrTheServiceHoldsIt() {
        val activity = launch()
        assertTrue(runBlocking { app.background.gate.open.first() })
        activity.pause().stop()
        assertFalse(runBlocking { app.background.gate.open.first() })
    }

    @Test
    fun callingOttoAsksToPostNotifications() {
        runBlocking { app.garage.update { it.add(CarId("gti"), "GTI") } }
        shadowOf(app).grantPermissions(MIC_PERMISSION)
        val activity = launch()
        compose.onNodeWithContentDescription("Open GTI").performClick()
        compose.onNodeWithText("Call Otto").performClick()
        val asked = shadowOf(activity.get()).lastRequestedPermission.requestedPermissions.toList()
        assertTrue(Manifest.permission.POST_NOTIFICATIONS in asked, "asked for $asked")
    }

    @Test
    fun theGarageOpensSettingsWhichKeepsTheAppearanceChosen() {
        val activity = launch().get()
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        compose.onNodeWithText("Dark").performClick()
        assertEquals(Appearance.Dark, app.savedAppearance.appearance.value)
        compose.waitForIdle()
        activity.screen("app-settings-dark").assertCorner(OttoColors.Dark.page)
    }

    @Test
    @Config(qualifiers = "night")
    fun followSystemDrawsTheDarkPageWhenThePhoneIsDark() {
        launch().get().screen("app-garage-follow-night").assertCorner(OttoColors.Dark.page)
    }

    @Test
    fun followSystemDrawsTheLightPageWhenThePhoneIsLight() {
        launch().get().screen("app-garage-follow-day").assertCorner(OttoColors.Light.page)
    }

    private companion object {
        const val CALL_BAR = "On a call with Otto, tap to return"
        const val HANG_UP = "Hang up"
        const val CLOSE = "Close"
        const val GARAGE = "My garage"
        const val SETTINGS = "Settings"
        const val BACKGROUND_REFUSED = "Android did not let Otto keep running in the background"
    }
}
