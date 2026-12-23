package app.otto

import android.Manifest
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.otto.ble.bluetoothPermissions
import app.otto.model.CarId
import app.otto.storage.forgetSharedPaths
import app.otto.ui.CallViewModel
import app.otto.ui.ReportIssueViewModel
import app.otto.voice.AskedCarPage
import app.otto.voice.AskedCarScreen
import app.otto.voice.AskedPage
import app.otto.voice.AskedScreen
import app.otto.voice.AudioMode
import app.otto.voice.ScreenAnswer
import app.otto.voice.ScreenAsk
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp")
class VoiceScreensTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()
    private val gti = CarId("gti")

    private fun onACall(): ActivityController<MainActivity> {
        runBlocking { app.graph.garage.update { it.add(gti, "GTI") } }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup()
        compose.waitUntil(GARAGE_LOADS_WITHIN_MILLIS) { app.graph.garage.garage.value != null }
        compose.runOnUiThread { ViewModelProvider(activity.get())[CallViewModel::class.java].start(AudioMode.ChatOnly) }
        compose.waitForIdle()
        return activity
    }

    private fun ask(ask: ScreenAsk): ScreenAnswer = compose.runOnUiThread { app.graph.screenDesk.ask(ask) }.also { compose.waitForIdle() }

    private fun open(page: AskedPage): ScreenAnswer = ask(ScreenAsk.Open(page))

    @BeforeTest
    fun readTheSharedPathsOfThisTest() = forgetSharedPaths()

    @AfterTest
    fun endTheCall() = app.graph.currentCall.close()

    @Test
    fun aScreenAskedForByVoiceOpensOverTheCallScreenAndTheCallStaysLive() {
        onACall()
        compose.onNodeWithText(HANG_UP).assertExists()
        assertEquals(ScreenAnswer.Done, open(AskedScreen.Adapter))
        compose.onNodeWithText(FIND_ADAPTERS).assertExists()
        compose.onNodeWithText(HANG_UP).assertDoesNotExist()
        compose.onNodeWithText(CALL_BAR).assertExists()
        assertTrue(app.graph.currentCall.onACall)
    }

    @Test
    fun everyScreenOpensWithTheCallBarShown() {
        onACall()
        (AskedScreen.entries + AskedCarScreen.entries.map { AskedCarPage(gti, it) }).forEach { page ->
            assertEquals(ScreenAnswer.Done, open(page), "$page")
            compose.onNodeWithText(CALL_BAR).assertExists("$page hides the call bar")
            assertTrue(app.graph.currentCall.onACall, "$page")
        }
    }

    @Test
    fun anAppOffTheScreenOpensNothingUntilItIsBack() {
        val activity = onACall()
        activity.pause().stop()
        assertEquals(ScreenAnswer.NotOnScreen, open(AskedScreen.Adapter))
        activity.restart().start().resume()
        compose.waitForIdle()
        compose.onNodeWithText(HANG_UP).assertExists()
        assertEquals(ScreenAnswer.Done, open(AskedScreen.Adapter))
    }

    @Test
    fun aSheetThatWaitsForTheUserKeepsTheScreenBehindItClosed() {
        val activity = onACall()
        compose.runOnUiThread { ViewModelProvider(activity.get())[ReportIssueViewModel::class.java].open() }
        compose.waitForIdle()
        assertEquals(ScreenAnswer.Covered, open(AskedScreen.Adapter))
        compose.onNodeWithText(FIND_ADAPTERS).assertDoesNotExist()
    }

    @Test
    fun theChatOpensOnTheCallScreenEvenFromAnotherScreen() {
        onACall()
        open(AskedScreen.Settings)
        assertEquals(ScreenAnswer.Done, ask(ScreenAsk.ShowChat))
        compose.onNodeWithText(HANG_UP).assertExists()
        compose.onNodeWithText("Chat").assertIsOn()
    }

    @Test
    fun aPhotoAskOpensTheCameraOverTheCallScreen() {
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)
        val activity = onACall()
        open(AskedScreen.Settings)
        assertEquals(ScreenAnswer.Done, ask(ScreenAsk.TakePhoto))
        val opened = generateSequence { shadowOf(activity.get()).nextStartedActivityForResult }.map { it.intent.action }.toList()
        assertContains(opened, MediaStore.ACTION_IMAGE_CAPTURE)
        compose.onNodeWithText(HANG_UP).assertExists()
    }

    @Test
    fun aPhoneWithNoCameraSaysItHasNone() {
        shadowOf(app.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, false)
        onACall()
        assertEquals(ScreenAnswer.NoAppForIt, ask(ScreenAsk.TakePhoto))
    }

    @Test
    fun lookingForAnAdapterOpensItsScreenAndAsksForNearbyDevicesAsTheButtonDoes() {
        val activity = onACall()
        assertEquals(ScreenAnswer.Done, ask(ScreenAsk.FindAdapter))
        compose.onNodeWithText("OBD adapter").assertExists()
        val asked = shadowOf(activity.get()).lastRequestedPermission?.requestedPermissions?.toList().orEmpty()
        assertTrue(asked.containsAll(bluetoothPermissions()), "asked for $asked")
    }

    private companion object {
        const val GARAGE_LOADS_WITHIN_MILLIS = 10_000L
        const val CALL_BAR = "On a call with Otto. Tap to return"
        const val HANG_UP = "Hang up"
        const val FIND_ADAPTERS = "Find adapters"
    }
}
