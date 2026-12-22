package app.otto.background

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import app.otto.MainActivity
import app.otto.garage.LinkState
import app.otto.garage.NearbyAdapter
import app.otto.voice.AudioMode
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(application = FakeBackgroundApp::class)
class OttoServiceTest {
    private val app = RuntimeEnvironment.getApplication() as FakeBackgroundApp
    private val aCall = BackgroundWork(AudioMode.Speaker, watching = null)
    private val aChat = BackgroundWork(AudioMode.ChatOnly, watching = null)
    private val aWatch = BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = true))

    @BeforeTest
    fun allowNotifications() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    private fun start(work: BackgroundWork?, intent: Intent = Intent(app, OttoService::class.java)): ServiceController<OttoService> {
        app.work.value = work
        return Robolectric.buildService(OttoService::class.java, intent).create().startCommand(0, 1).also { idle() }
    }

    private fun idle() = ShadowLooper.idleMainLooper()

    private fun ServiceController<OttoService>.shown(): Notification = assertNotNull(shadowOf(get()).lastForegroundNotification)

    private fun ServiceController<OttoService>.stopped() = shadowOf(get()).isStoppedBySelf

    private fun Notification.title() = extras.getString(NotificationCompat.EXTRA_TITLE)

    private fun Notification.text() = extras.getString(NotificationCompat.EXTRA_TEXT)

    private fun Notification.action(): Notification.Action = actions.single()

    private fun ServiceController<OttoService>.tap(action: Notification.Action) = withIntent(shadowOf(action.actionIntent).savedIntent).startCommand(0, 2).also { idle() }

    @Test
    fun aCallShowsCallWithOttoAndAHangUpAction() {
        val service = start(aCall)
        assertEquals("Call with Otto", service.shown().title())
        assertEquals("Hang up", service.shown().action().title)
        assertTrue(service.shown().flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertFalse(service.stopped())
    }

    @Test
    fun aChatOnlyCallRunsAsAShortServiceWithAHangUpAction() {
        val service = start(aChat)
        assertEquals("Call with Otto", service.shown().title())
        assertEquals("Hang up", service.shown().action().title)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE, service.get().foregroundServiceType)
        assertFalse(service.stopped())
    }

    @Test
    fun aShortServiceStopsWhenItsTimeRunsOut() {
        val service = start(aChat)
        service.get().onTimeout(1)
        assertTrue(service.stopped())
    }

    @Test
    fun hangingUpFromTheNotificationEndsTheCallAndStopsTheService() {
        val service = start(aCall)
        service.tap(service.shown().action())
        assertEquals(1, app.hungUp)
        assertTrue(service.stopped())
        assertTrue("Otto/Voice hang up from the notification" in app.lines, app.lines.joinToString("\n"))
    }

    @Test
    fun aHeldLinkShowsOttoIsWatchingTheCarWithADisconnectAction() {
        val service = start(aWatch)
        assertEquals("Otto is watching GTI", service.shown().title())
        assertEquals("Disconnect", service.shown().action().title)
    }

    @Test
    fun aConnectedWatchSaysWhichAdapterIsConnected() {
        val service = start(aWatch)
        assertEquals("Connected to OBDLink CX.", service.shown().text())
    }

    @Test
    fun theLogOfAWatchNamesTheAdapterAndNotTheCar() {
        start(aWatch)
        assertTrue("Otto/Ble background service shows call=null adapter=OBDLink CX connected=true" in app.lines, app.lines.joinToString("\n"))
        assertTrue(app.lines.none { "GTI" in it }, app.lines.joinToString("\n"))
    }

    @Test
    fun onlyAStartByAndroidAfterAKillIsLoggedAsOne() {
        val service = start(aWatch)
        assertTrue(app.lines.none { "again by Android" in it }, app.lines.joinToString("\n"))
        service.get().onStartCommand(null, 0, 2)
        assertTrue("Otto/Ble background service started again by Android" in app.lines, app.lines.joinToString("\n"))
    }

    @Test
    fun aWaitingWatchSaysOttoConnectsWhenTheAdapterIsInRange() {
        val service = start(BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = false)))
        assertEquals("Waiting for OBDLink CX. Otto connects when it is in range.", service.shown().text())
    }

    @Test
    fun aCallWithAWatchKeepsTheCallText() {
        val service = start(BackgroundWork(AudioMode.Speaker, watching = Watching("GTI", "OBDLink CX", connected = true)))
        assertEquals("Tap to go back to the call.", service.shown().text())
    }

    @Test
    fun theWatchTextFollowsTheLinkWhileTheServiceRuns() {
        val service = start(BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = false)))
        app.work.value = aWatch
        idle()
        assertEquals("Connected to OBDLink CX.", service.shown().text())
    }

    @Test
    fun disconnectFromTheNotificationReleasesTheLinkAndStopsTheService() {
        val service = start(aWatch)
        service.tap(service.shown().action())
        assertEquals(1, app.disconnected)
        assertTrue(service.stopped())
        assertTrue("Otto/Ble disconnect from the notification" in app.lines, app.lines.joinToString("\n"))
    }

    @Test
    fun endingTheCallSwitchesTheNotificationToTheWatch() {
        val service = start(BackgroundWork(AudioMode.Speaker, watching = Watching("GTI", "OBDLink CX", connected = true)))
        service.tap(service.shown().action())
        assertEquals("Otto is watching GTI", service.shown().title())
        assertFalse(service.stopped())
    }

    @Test
    fun theServiceFollowsTheWorkAndStopsWhenItEnds() {
        val service = start(aWatch)
        app.work.value = aCall
        idle()
        assertEquals("Call with Otto", service.shown().title())
        app.work.value = BackgroundWork.None
        idle()
        assertTrue(service.stopped())
        assertTrue(shadowOf(service.get()).isForegroundStopped)
    }

    @Test
    fun aLinkThatFallsAsleepStopsTheServiceRemovesTheNotificationAndShutsTheGate() {
        val service = start(BackgroundWork(call = null, watching = Watching("GTI", "OBDLink CX", connected = false)))
        app.work.value = runBlocking { backgroundWork(flowOf(null), flowOf(LinkState.Asleep(NearbyAdapter("00:11", "OBDLink CX"))), flowOf(null)).first() }
        idle()
        assertTrue(service.stopped())
        assertTrue(shadowOf(service.get()).isForegroundStopped)
        assertFalse(linkOpen())
    }

    @Test
    fun startedWithNothingToDoItStopsAtOnce() {
        val service = start(BackgroundWork.None)
        assertTrue(service.stopped())
    }

    @Test
    fun startedBeforeItsWorkIsKnownItWaitsAndThenShowsTheWork() {
        val service = start(work = null)
        assertFalse(service.stopped())
        app.work.value = aWatch
        idle()
        assertEquals("Otto is watching GTI", service.shown().title())
        assertFalse(service.stopped())
    }

    @Test
    fun startedBeforeItsWorkIsKnownItStopsWhenThereIsNothingToDo() {
        val service = start(work = null)
        app.work.value = BackgroundWork.None
        idle()
        assertTrue(service.stopped())
    }

    @Test
    fun tappingTheNotificationOpensTheApp() {
        val service = start(aCall)
        val open = shadowOf(service.shown().contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, open.component?.className)
        assertTrue(open.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
    }

    @Test
    fun theNotificationUsesAQuietChannel() {
        val service = start(aWatch)
        val channel = app.getSystemService(NotificationManager::class.java).getNotificationChannel(service.shown().channelId)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
    }

    @Test
    fun aForegroundStartAndroidRefusesTwiceRaisesTheNoticeAndStops() {
        app.work.value = aCall
        val service = Robolectric.buildService(OttoService::class.java, Intent(app, OttoService::class.java))
        shadowOf(service.get()).setThrowInStartForeground(IllegalStateException("not allowed"))
        service.create().startCommand(0, 1)
        idle()
        assertTrue(app.background.refusal.raised.value)
        assertTrue(service.stopped())
        assertTrue("Otto/Voice background service gave up after a refusal" in app.lines, app.lines.joinToString("\n"))
    }

    @Test
    fun aServiceStartAndroidRefusesOnceIsRetried() {
        var tries = 0
        val refusingOnce = object : ContextWrapper(app) {
            override fun startService(service: Intent): ComponentName? {
                if (tries++ == 0) throw IllegalStateException("app is in background")
                return super.startService(service)
            }
        }
        refusingOnce.startOttoService(aCall, app.background)
        assertEquals(2, tries)
        assertFalse(app.background.refusal.raised.value)
        assertEquals(OttoService::class.java.name, shadowOf(app).nextStartedService.component?.className)
    }

    @Test
    fun aServiceShowingTheWatchKeepsTheLinkOpenUntilItStops() {
        start(aWatch)
        assertTrue(linkOpen())
        app.work.value = BackgroundWork.None
        idle()
        assertFalse(linkOpen())
    }

    @Test
    fun androidDestroyingAServiceThatShowsTheWatchShutsTheLink() {
        val service = start(aWatch)
        assertTrue(linkOpen())
        service.destroy()
        idle()
        assertFalse(linkOpen())
    }

    @Test
    fun aRefusedForegroundStartKeepsTheLinkShut() {
        app.work.value = aWatch
        val service = Robolectric.buildService(OttoService::class.java, Intent(app, OttoService::class.java))
        shadowOf(service.get()).setThrowInStartForeground(IllegalStateException("not allowed"))
        service.create().startCommand(0, 1)
        idle()
        assertFalse(linkOpen())
    }

    private fun linkOpen() = runBlocking { app.background.gate.open.first() }

    @Test
    fun androidRestartsTheServiceAfterItKillsTheProcess() {
        app.work.value = aWatch
        val service = Robolectric.buildService(OttoService::class.java).create().get()
        assertEquals(Service.START_STICKY, service.onStartCommand(null, 0, 1))
    }

    @Test
    fun withNotificationsDeniedTheServiceStillRuns() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val service = start(aCall)
        assertEquals("Call with Otto", service.shown().title())
        assertFalse(service.stopped())
    }
}
