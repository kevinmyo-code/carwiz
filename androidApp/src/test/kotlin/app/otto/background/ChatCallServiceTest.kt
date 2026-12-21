package app.otto.background

import android.Manifest
import android.content.Intent
import app.otto.voice.AudioMode
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = FakeBackgroundApp::class)
class ChatCallServiceTest {
    private val app = RuntimeEnvironment.getApplication() as FakeBackgroundApp
    private val aChat = BackgroundWork(AudioMode.ChatOnly, watching = null)
    private val aCall = BackgroundWork(AudioMode.Speaker, watching = null)
    private val work = MutableStateFlow(BackgroundWork.None)
    private val appShown = MutableStateFlow(true)
    private val started = mutableListOf<BackgroundWork>()

    @BeforeTest
    fun allowNotifications() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    private fun TestScope.keepStarted() {
        backgroundScope.launch { keepServiceStarted(work, appShown, start = { started += it }, stopped = {}) }
        runCurrent()
    }

    private fun TestScope.appIsShown(shown: Boolean) {
        appShown.value = shown
        runCurrent()
    }

    private fun service(work: BackgroundWork): ServiceController<OttoService> {
        app.work.value = work
        return Robolectric.buildService(OttoService::class.java, Intent(app, OttoService::class.java)).create().startCommand(0, 1).also { ShadowLooper.idleMainLooper() }
    }

    @Test
    fun aChatCallOnScreenStartsNoService() = runTest {
        keepStarted()
        work.value = aChat
        runCurrent()
        assertEquals(emptyList(), started)
    }

    @Test
    fun aChatCallStartsItsShortServiceEachTimeTheAppLeavesTheScreen() = runTest {
        keepStarted()
        work.value = aChat
        runCurrent()
        appIsShown(false)
        assertEquals(listOf(aChat), started)
        appIsShown(true)
        appIsShown(false)
        assertEquals(listOf(aChat, aChat), started)
    }

    @Test
    fun switchingAChatCallToSpeakerStartsTheService() = runTest {
        keepStarted()
        work.value = aChat
        runCurrent()
        work.value = aCall
        runCurrent()
        assertEquals(listOf(aCall), started)
    }

    @Test
    fun anAdapterThatConnectsDuringAChatCallStartsTheService() = runTest {
        keepStarted()
        work.value = aChat
        runCurrent()
        val watched = aChat.copy(watching = Watching("GTI", "OBDLink CX", connected = true))
        work.value = watched
        runCurrent()
        assertEquals(listOf(watched), started)
    }

    @Test
    fun theShortServiceStopsWhenTheAppReturnsToTheScreen() {
        val service = service(aChat)
        assertNotNull(shadowOf(service.get()).lastForegroundNotification)
        assertFalse(shadowOf(service.get()).isStoppedBySelf)
        app.background.gate.appShown(true)
        ShadowLooper.idleMainLooper()
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertTrue(shadowOf(service.get()).isForegroundStopped)
    }

    @Test
    fun aShortServiceStartedWhileTheAppIsOnScreenStopsAtOnce() {
        app.background.gate.appShown(true)
        val service = service(aChat)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun aSpokenCallKeepsItsServiceWhenTheAppReturnsToTheScreen() {
        val service = service(aCall)
        app.background.gate.appShown(true)
        ShadowLooper.idleMainLooper()
        assertFalse(shadowOf(service.get()).isStoppedBySelf)
    }
}
