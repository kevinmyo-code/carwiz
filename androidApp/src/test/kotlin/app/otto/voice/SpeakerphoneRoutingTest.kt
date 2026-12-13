package app.otto.voice

import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Looper
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.toJavaDuration
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class SpeakerphoneRoutingTest {
    private val app = RuntimeEnvironment.getApplication()
    private val audio = app.getSystemService(AudioManager::class.java)
    private val log = mutableListOf<String>()
    private val speaker = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER).build()
    private val carKit = AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BLUETOOTH_SCO).build()

    private val scoAsked = "route mode=Handset device=bluetooth_sco sco=asked"

    private fun route() = callAudioRouting(app, { log += it }) { true }

    private fun routing() = route().routing

    private fun sco(state: Int) {
        @Suppress("DEPRECATION")
        app.sendStickyBroadcast(Intent(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED).putExtra(AudioManager.EXTRA_SCO_AUDIO_STATE, state))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun focusChange(change: Int) {
        ReflectionHelpers.callInstanceMethod<AudioManager.OnAudioFocusChangeListener>(
            shadowOf(audio).lastAudioFocusRequest.audioFocusRequest,
            "getOnAudioFocusChangeListener",
        ).onAudioFocusChange(change)
    }

    @Test
    fun theSpeakerphoneSwitchRoutesTheCallWithNoCarConnected() {
        val routing = routing()
        assertTrue(routing.route(AudioMode.Speaker))
        assertEquals(AudioManager.MODE_IN_COMMUNICATION, audio.mode)
        assertTrue(audio.isSpeakerphoneOn)
        routing.route(AudioMode.Handset)
        assertFalse(audio.isSpeakerphoneOn)
        routing.route(AudioMode.Speaker)
        routing.release()
        assertFalse(audio.isSpeakerphoneOn)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    fun aHandsFreeCallGoesToTheCarOnlyOnceScoReportsConnected() {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val routing = routing()
        assertTrue(routing.route(AudioMode.Handset))
        assertFalse(audio.isBluetoothScoOn)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTING)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        assertTrue(audio.isBluetoothScoOn)
        assertFalse(audio.isSpeakerphoneOn)
        assertTrue("route mode=Handset device=bluetooth_sco sco=connected" in log, "log $log")
        routing.release()
        assertFalse(audio.isBluetoothScoOn)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    fun theSpeakerStaysOnThePhoneWithTheCarConnected() {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val routing = routing()
        routing.route(AudioMode.Handset)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        assertTrue(routing.route(AudioMode.Speaker))
        assertTrue(audio.isSpeakerphoneOn)
        assertFalse(audio.isBluetoothScoOn)
        assertTrue("route mode=Speaker device=speaker" in log, "log $log")
    }

    @Test
    fun scoThatNeverConnectsFallsBackToTheSpeakerAfterTheWait() = runTest {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val route = route()
        val refusals = refusalsSeen(route)
        route.routing.route(AudioMode.Handset)
        shadowOf(Looper.getMainLooper()).idleFor(scoConnectWait.toJavaDuration())
        assertTrue(audio.isSpeakerphoneOn)
        assertFalse(audio.isBluetoothScoOn)
        assertTrue(log.any { it.startsWith("route mode=Handset device=speaker sco=no_connect_after_ms=") }, "log $log")
        runCurrent()
        assertEquals(1, refusals.size)
    }

    @Test
    fun aCarThatRefusedScoGoesStraightToTheSpeakerWhenTheSpeakerTurnsOff() = runTest {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val route = route()
        val refusals = refusalsSeen(route)
        route.routing.route(AudioMode.Handset)
        shadowOf(Looper.getMainLooper()).idleFor(scoConnectWait.toJavaDuration().minusMillis(1))
        runCurrent()
        assertFalse(audio.isSpeakerphoneOn)
        assertEquals(0, refusals.size)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1))
        runCurrent()
        assertTrue(audio.isSpeakerphoneOn)
        assertEquals(1, refusals.size)
        route.routing.route(AudioMode.Speaker)
        route.routing.route(AudioMode.Handset)
        runCurrent()
        assertTrue(audio.isSpeakerphoneOn)
        assertFalse(audio.isBluetoothScoOn)
        assertEquals(2, refusals.size)
        assertEquals(1, log.count { it == scoAsked }, "log $log")
        assertTrue("route mode=Handset device=speaker sco skipped=refused_before" in log, "log $log")
        assertTrue(route.bluetooth.value)
    }

    @Test
    fun aCarThatReconnectsIsAskedForScoAgain() = runTest {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val route = route()
        refuseThenSkip(route)
        shadowOf(audio).removeOutputDevice(carKit, true)
        shadowOf(audio).addOutputDevice(carKit, true)
        route.routing.route(AudioMode.Speaker)
        route.routing.route(AudioMode.Handset)
        assertFalse(audio.isSpeakerphoneOn)
        assertEquals(2, log.count { it == scoAsked }, "log $log")
    }

    @Test
    fun aNewCallAsksACarThatRefusedTheLastCallForScoAgain() = runTest {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val first = route()
        refuseThenSkip(first)
        first.routing.release()
        route().routing.route(AudioMode.Handset)
        assertFalse(audio.isSpeakerphoneOn)
        assertEquals(2, log.count { it == scoAsked }, "log $log")
    }

    private fun TestScope.refuseThenSkip(route: CallAudioRoute) {
        val refusals = refusalsSeen(route)
        route.routing.route(AudioMode.Handset)
        shadowOf(Looper.getMainLooper()).idleFor(scoConnectWait.toJavaDuration())
        route.routing.route(AudioMode.Speaker)
        route.routing.route(AudioMode.Handset)
        runCurrent()
        assertTrue(audio.isSpeakerphoneOn)
        assertEquals(2, refusals.size)
    }

    @Test
    fun scoThatDropsWhileConnectingFallsBackToTheSpeaker() = runTest {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val route = route()
        val refusals = refusalsSeen(route)
        route.routing.route(AudioMode.Handset)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTING)
        sco(AudioManager.SCO_AUDIO_STATE_DISCONNECTED)
        assertTrue(audio.isSpeakerphoneOn)
        assertTrue("route mode=Handset device=speaker sco=disconnected" in log, "log $log")
        runCurrent()
        assertEquals(1, refusals.size)
    }

    @Test
    fun aDisconnectLeftOverFromBeforeTheCallIsNotAFailure() {
        sco(AudioManager.SCO_AUDIO_STATE_DISCONNECTED)
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        routing().route(AudioMode.Handset)
        shadowOf(Looper.getMainLooper()).idle()
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        assertTrue(audio.isBluetoothScoOn)
    }

    @Test
    fun theWatchSeesACarConnectAndDropMidCall() {
        shadowOf(audio).setOutputDevices(listOf(speaker))
        val route = route()
        route.routing.route(AudioMode.Speaker)
        assertFalse(route.bluetooth.value)
        shadowOf(audio).addOutputDevice(carKit, true)
        assertTrue(route.bluetooth.value)
        shadowOf(audio).removeOutputDevice(carKit, true)
        assertFalse(route.bluetooth.value)
        assertTrue(log.any { it == "bluetooth removed device=bluetooth_sco" }, "log $log")
    }

    @Test
    fun aPhoneCallReleasesScoWithoutTurningTheSpeakerOnAndItsEndStartsScoAgain() {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        routing().route(AudioMode.Handset)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        focusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        sco(AudioManager.SCO_AUDIO_STATE_DISCONNECTED)
        assertFalse(audio.isSpeakerphoneOn)
        assertFalse(audio.isBluetoothScoOn)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
        focusChange(AudioManager.AUDIOFOCUS_GAIN)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        assertTrue(audio.isBluetoothScoOn)
        assertFalse(audio.isSpeakerphoneOn)
    }
}
