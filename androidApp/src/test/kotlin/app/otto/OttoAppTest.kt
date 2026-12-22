package app.otto

import android.Manifest
import android.content.Intent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.otto.background.BackgroundWork
import app.otto.ble.bluetoothPermissions
import app.otto.garage.ScanState
import app.otto.model.CarId
import app.otto.settings.Appearance
import app.otto.storage.PastCallsFolder
import app.otto.theme.OttoColors
import app.otto.ui.assertCorner
import app.otto.ui.assertTopCorner
import app.otto.ui.screen
import app.otto.ui.CallViewModel
import app.otto.voice.AudioMode
import app.otto.voice.MIC_PERMISSION
import app.otto.voice.PastCalls
import java.io.File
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
@Config(qualifiers = "w360dp-h780dp")
class OttoAppTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<OttoApplication>()

    private fun launch(): ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup().also {
        compose.waitUntil(GARAGE_LOADS_WITHIN_MILLIS) { app.graph.garage.garage.value != null }
        compose.waitForIdle()
    }

    private fun ActivityController<MainActivity>.calls() = ViewModelProvider(get())[CallViewModel::class.java]

    private fun ActivityController<MainActivity>.callHiddenBehindHome(): CallViewModel = calls().also {
        compose.runOnUiThread { it.start(AudioMode.ChatOnly) }
        compose.runOnUiThread { it.hide() }
        compose.waitForIdle()
    }

    private fun endTheCall() {
        compose.runOnUiThread { app.graph.currentCall.end() }
        compose.waitForIdle()
    }

    private fun assertPastCalls(count: Int) {
        compose.waitForIdle()
        assertEquals(count, (app.graph.callHistory.calls.value as? PastCalls.Kept)?.calls?.size)
    }

    private fun aCarSoHomeIsShown() = runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }

    private fun openPastCallsFromSettings() {
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        compose.onNodeWithText(PAST_CALLS).performClick()
    }

    private fun ActivityController<MainActivity>.tapTheNotification() {
        compose.runOnUiThread { newIntent(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)) }
        compose.waitForIdle()
    }

    @Test
    fun aLiveCallBehindHomeShowsTheCallBarWhichReturnsToTheCall() {
        launch().callHiddenBehindHome()
        compose.onNodeWithText(CALL_BAR).performClick()
        compose.onNodeWithText(HANG_UP).assertExists()
        compose.onNodeWithText(CALL_BAR).assertDoesNotExist()
        app.graph.currentCall.close()
    }

    @Test
    fun theCallScreenPaintsTheStatusBarWithTheCallPage() {
        val activity = launch()
        compose.runOnUiThread {
            activity.calls().start(AudioMode.ChatOnly)
            ViewCompat.dispatchApplyWindowInsets(activity.get().window.decorView, statusBarOnly)
        }
        compose.waitForIdle()
        activity.get().screen("app-call-status-bar").assertTopCorner(OttoColors.Light.callPage)
        app.graph.currentCall.close()
    }

    @Test
    fun hangingUpReturnsHomeWithNoCallBar() {
        val calls = launch().calls()
        compose.runOnUiThread { calls.start(AudioMode.ChatOnly) }
        compose.onNodeWithText(HANG_UP).performClick()
        compose.onNodeWithText(HOME, substring = true).assertExists()
        compose.onNodeWithText(CALL_BAR).assertDoesNotExist()
    }

    @Test
    fun everyCallStartedFromACarHangsUpOntoHome() {
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        val calls = launch().calls()
        repeat(2) {
            compose.onNodeWithText(CODES_TILE).performClick()
            compose.runOnUiThread { calls.start(AudioMode.ChatOnly) }
            compose.onNodeWithText(HANG_UP).performClick()
            compose.onNodeWithText(HOME, substring = true).assertExists()
        }
    }

    @Test
    fun aFirstInstallOffersToSetUpTheFirstCarAndChatStartsATypedCall() {
        launch()
        compose.onNodeWithText(FIRST_RUN).assertExists()
        compose.onNodeWithText("Chat with Otto").performClick()
        compose.onNodeWithText(AGREE).performClick()
        compose.onNodeWithText(HANG_UP).assertExists()
        assertEquals(AudioMode.ChatOnly, app.graph.currentCall.call.value?.mode?.value)
        app.graph.currentCall.close()
    }

    @Test
    fun theFirstChatAsksBeforeSendingAnythingAndNotNowStartsNoCall() {
        launch()
        compose.onNodeWithText("Chat with Otto").performClick()
        compose.onNodeWithText(AI_CONSENT).assertExists()
        compose.onNodeWithText("Not now").performClick()
        compose.onNodeWithText(AI_CONSENT).assertDoesNotExist()
        compose.onNodeWithText(FIRST_RUN).assertExists()
        assertEquals(null, app.graph.currentCall.call.value)
    }

    @Test
    fun afterAgreeingOnceTheNextChatStartsWithoutAsking() {
        launch()
        compose.onNodeWithText("Chat with Otto").performClick()
        compose.onNodeWithText(AGREE).performClick()
        compose.onNodeWithText(HANG_UP).performClick()
        compose.onNodeWithText("Chat with Otto").performClick()
        compose.onNodeWithText(AI_CONSENT).assertDoesNotExist()
        compose.onNodeWithText(HANG_UP).assertExists()
        app.graph.currentCall.close()
    }

    @Test
    fun aGarageWithACarShowsHomeInsteadOfTheFirstRun() {
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        launch()
        compose.onNodeWithText("About GTI").assertExists()
        compose.onNodeWithText(FIRST_RUN).assertDoesNotExist()
    }

    @Test
    fun anEndedCallShowsNoCallBar() {
        launch().callHiddenBehindHome()
        endTheCall()
        compose.onNodeWithText(CALL_BAR).assertDoesNotExist()
        compose.onNodeWithText(HOME, substring = true).assertExists()
    }

    @Test
    fun tappingTheNotificationDuringACallOpensTheCallScreen() {
        val activity = launch()
        activity.callHiddenBehindHome()
        activity.tapTheNotification()
        compose.onNodeWithText(HANG_UP).assertExists()
        app.graph.currentCall.close()
    }

    @Test
    fun tappingTheNotificationAfterTheCallEndedKeepsHome() {
        val activity = launch()
        activity.callHiddenBehindHome()
        endTheCall()
        activity.tapTheNotification()
        compose.onNodeWithText(HOME, substring = true).assertExists()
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
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        shadowOf(app).grantPermissions(MIC_PERMISSION)
        val activity = launch()
        compose.onNodeWithText(CODES_TILE).performClick()
        compose.onNodeWithText("About GTI").performClick()
        compose.onNodeWithText(AGREE).performClick()
        val asked = shadowOf(activity.get()).lastRequestedPermission.requestedPermissions.toList()
        assertTrue(Manifest.permission.POST_NOTIFICATIONS in asked, "asked for $asked")
    }

    @Test
    fun scanningAsksForNearbyDevicesBeforeItSearches() {
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        val activity = launch()
        compose.onNodeWithText(CODES_TILE).performClick()
        val scan = hasText(SCAN) and hasClickAction()
        compose.onNode(hasScrollAction()).performScrollToNode(scan)
        compose.onNode(hasText(SCAN) and hasClickAction()).performClick()
        val asked = shadowOf(activity.get()).lastRequestedPermission?.requestedPermissions?.toList().orEmpty()
        assertTrue(asked.containsAll(bluetoothPermissions()), "asked for $asked")
        assertEquals(ScanState.Idle, app.graph.carWatch.scanning.state.value)
    }

    @Test
    fun hangingUpSaysTheCallWasSaved() {
        aCarSoHomeIsShown()
        val calls = launch().calls()
        compose.runOnUiThread { calls.start(AudioMode.ChatOnly) }
        compose.onNodeWithText(HANG_UP).performClick()
        assertPastCalls(1)
        compose.onNodeWithText(HOME).assertExists()
        compose.onNodeWithText(CALL_SAVED).assertExists()
    }

    @Test
    fun aCallThatEndsIsListedInPastCallsAndOpensAsATranscript() {
        aCarSoHomeIsShown()
        val calls = launch().calls()
        compose.runOnUiThread { calls.start(AudioMode.ChatOnly) }
        compose.onNodeWithText(HANG_UP).performClick()
        assertPastCalls(1)
        openPastCallsFromSettings()
        compose.onNodeWithContentDescription(OPEN_PAST_CALL, substring = true).performClick()
        compose.onNodeWithText("Call about GTI").assertExists()
        compose.onAllNodesWithText("Otto · 0:00").assertCountEquals(2)
        compose.onNodeWithText("Before we start, is your adapter plugged in? I can read the rest from your car.").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription(OPEN_PAST_CALL, substring = true).assertExists()
    }

    @Test
    fun aCallDeletedFromItsTranscriptLeavesPastCalls() {
        aCarSoHomeIsShown()
        val calls = launch().calls()
        compose.runOnUiThread { calls.start(AudioMode.ChatOnly) }
        compose.onNodeWithText(HANG_UP).performClick()
        assertPastCalls(1)
        openPastCallsFromSettings()
        compose.onNodeWithContentDescription(OPEN_PAST_CALL, substring = true).performClick()
        compose.onNodeWithContentDescription("Delete this call").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertPastCalls(0)
        compose.onNodeWithText("No calls yet.").assertExists()
        assertTrue(File(app.filesDir, PastCallsFolder.NAME).walk().filter(File::isFile).none { OTTO_LINE in it.readText() })
    }

    @Test
    fun aTranscriptWhoseCallIsDeletedElsewhereGoesBackToPastCalls() {
        aCarSoHomeIsShown()
        val activity = launch()
        val calls = activity.calls()
        compose.runOnUiThread { calls.start(AudioMode.ChatOnly) }
        compose.onNodeWithText(HANG_UP).performClick()
        assertPastCalls(1)
        openPastCallsFromSettings()
        compose.onNodeWithContentDescription(OPEN_PAST_CALL, substring = true).performClick()
        runBlocking { app.graph.callHistory.deleteAll() }
        assertPastCalls(0)
        compose.onNodeWithText("No calls yet.").assertExists()
        compose.runOnUiThread { activity.get().onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText(SETTINGS).assertExists()
    }

    @Test
    fun scanCodesOnTheCarOpensTheCodesScreenAndScansAtOnce() {
        aCarSoHomeIsShown()
        launch()
        compose.onNodeWithText("Codes").performClick()
        compose.onNodeWithText("Scan codes").performClick()
        compose.onNodeWithText("No adapter is connected.", substring = true).assertExists()
    }

    @Test
    fun maintenanceOpenedFromHomeGoesBackHome() {
        runBlocking { app.graph.garage.update { it.add(CarId("gti"), "GTI") } }
        val activity = launch()
        compose.onNodeWithText("Maintenance").performClick()
        compose.onNodeWithText("Upcoming service").assertExists()
        compose.onNodeWithText("About GTI").assertDoesNotExist()
        compose.runOnUiThread { activity.get().onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("About GTI").assertExists()
    }

    @Test
    fun homeOpensSettingsWhichKeepsTheAppearanceChosen() {
        val activity = launch().get()
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        compose.onNodeWithText("Dark").performClick()
        assertEquals(Appearance.Dark, app.savedAppearance.appearance.value)
        compose.waitForIdle()
        activity.screen("app-settings-dark").assertCorner(OttoColors.Dark.page)
    }

    @Test
    fun settingsTurnsHelpImproveOttoOffAndKeepsTheChoice() {
        launch()
        assertTrue(app.savedHelpImprove.on.value)
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        compose.onNodeWithText("Help improve Otto").performScrollTo().performClick()
        assertFalse(app.savedHelpImprove.on.value)
    }

    @Test
    fun settingsTurnsRememberBetweenCallsOffAndKeepsTheChoice() {
        launch()
        assertTrue(app.savedRemembers.on.value)
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        compose.onNodeWithText("Remember between calls").performScrollTo().performClick()
        assertFalse(app.savedRemembers.on.value)
    }

    @Test
    fun settingsOpensWhatOttoRemembersAndBackReturnsToSettings() {
        val activity = launch()
        compose.onNodeWithContentDescription(SETTINGS).performClick()
        compose.onNodeWithText("What Otto remembers").performScrollTo().performClick()
        compose.onNodeWithText("Nothing yet.").assertExists()
        compose.runOnUiThread { activity.get().onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Remember between calls").performScrollTo().assertExists()
    }

    @Test
    @Config(qualifiers = "+night")
    fun aNewInstallDrawsTheLightPageEvenWhenThePhoneIsDark() {
        launch().get().screen("app-home-new-install-night").assertCorner(OttoColors.Light.page)
    }

    @Test
    @Config(qualifiers = "+night")
    fun followSystemDrawsTheDarkPageWhenThePhoneIsDark() {
        app.savedAppearance.choose(Appearance.FollowSystem)
        launch().get().screen("app-home-follow-night").assertCorner(OttoColors.Dark.page)
    }

    @Test
    fun followSystemDrawsTheLightPageWhenThePhoneIsLight() {
        app.savedAppearance.choose(Appearance.FollowSystem)
        launch().get().screen("app-home-follow-day").assertCorner(OttoColors.Light.page)
    }

    private companion object {
        val statusBarOnly: WindowInsetsCompat = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 48, 0, 0)).build()
        const val GARAGE_LOADS_WITHIN_MILLIS = 10_000L
        const val CALL_BAR = "On a call with Otto. Tap to return"
        const val HANG_UP = "Hang up"
        const val AI_CONSENT = "Before you talk to Otto"
        const val AGREE = "Agree and continue"
        const val CLOSE = "Close"
        const val SCAN = "Scan"
        const val HOME = "Call Otto"
        const val CODES_TILE = "Codes"
        const val FIRST_RUN = "Set up your first car"
        const val SETTINGS = "Settings"
        const val PAST_CALLS = "Past calls"
        const val CALL_SAVED = "Call saved to Past calls"
        const val OTTO_LINE = "Otto here"
        const val OPEN_PAST_CALL = "Open the call of"
        const val BACKGROUND_REFUSED = "Android did not let Otto keep running in the background"
    }
}
