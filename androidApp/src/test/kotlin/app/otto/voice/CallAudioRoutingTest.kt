package app.otto.voice

import android.media.AudioDeviceInfo
import android.media.AudioManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.AudioDeviceInfoBuilder

@RunWith(RobolectricTestRunner::class)
class CallAudioRoutingTest {
    private val app = RuntimeEnvironment.getApplication()
    private val audio = app.getSystemService(AudioManager::class.java)
    private val log = mutableListOf<String>()
    private var bluetoothAllowed = true

    private fun device(type: Int): AudioDeviceInfo = AudioDeviceInfoBuilder.newBuilder().setType(type).build()

    private fun route() = callAudioRouting(app, { log += it }) { bluetoothAllowed }

    private fun routing() = route().routing

    private val speaker = device(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
    private val earpiece = device(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)
    private val carKit = device(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)

    @Test
    fun onAndroid12AndLaterSpeakerAndHandsetPickTheCommunicationDevice() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker))
        val routing = routing()
        routing.route(AudioMode.Speaker)
        assertEquals(AudioManager.MODE_IN_COMMUNICATION, audio.mode)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
        routing.route(AudioMode.Handset)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, audio.communicationDevice?.type)
        routing.route(AudioMode.ChatOnly)
        assertNull(audio.communicationDevice)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    fun theSpeakerOffGoesToTheCarsBluetoothWhenItIsConnected() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit))
        assertTrue(routing().route(AudioMode.Handset))
        assertEquals(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, audio.communicationDevice?.type)
        assertEquals(AudioManager.MODE_IN_COMMUNICATION, audio.mode)
        assertTrue("route mode=Handset device=bluetooth_sco ok=true" in log, "log $log")
    }

    @Test
    fun aCarAlreadyHoldingTheCallIsStillLoggedAsTheChosenDevice() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker, carKit))
        audio.setCommunicationDevice(carKit)
        assertTrue(routing().route(AudioMode.Handset))
        assertTrue("route mode=Handset device=bluetooth_sco ok=true" in log, "log $log")
    }

    @Test
    fun aBluetoothLeHeadsetCountsAsTheCarsBluetooth() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, device(AudioDeviceInfo.TYPE_BLE_HEADSET)))
        routing().route(AudioMode.Handset)
        assertEquals(AudioDeviceInfo.TYPE_BLE_HEADSET, audio.communicationDevice?.type)
    }

    @Test
    fun theSpeakerStaysTheSpeakerWithBluetoothConnected() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit))
        routing().route(AudioMode.Speaker)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
    }

    @Test
    fun aCallEndsWithTheRouteClearedAfterBluetooth() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, carKit))
        val routing = routing()
        routing.route(AudioMode.Handset)
        routing.release()
        assertNull(audio.communicationDevice)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    fun aRefusedRouteIsLoggedWithTheMissingBluetoothPermission() = runTest {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit))
        bluetoothAllowed = false
        shadowOf(audio).lockCommunicationDevice(true)
        val route = route()
        val refusals = refusalsSeen(route)
        try {
            assertFalse(route.routing.route(AudioMode.Handset))
        } finally {
            shadowOf(audio).lockCommunicationDevice(false)
        }
        assertTrue("route mode=Handset device=bluetooth_sco ok=false bluetooth_connect=denied" in log, "log $log")
        assertTrue("route mode=Handset device=speaker ok=false bluetooth_connect=denied" in log, "log $log")
        assertTrue(log.none { "device=earpiece" in it }, "log $log")
        runCurrent()
        assertEquals(1, refusals.size)
    }

    @Test
    fun aCarThatRefusesTheCallAgainSaysSoAgain() = runTest {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit))
        bluetoothAllowed = false
        shadowOf(audio).lockCommunicationDevice(true)
        val route = route()
        val refusals = refusalsSeen(route)
        try {
            route.routing.route(AudioMode.Handset)
            route.routing.route(AudioMode.Speaker)
            route.routing.route(AudioMode.Handset)
        } finally {
            shadowOf(audio).lockCommunicationDevice(false)
        }
        runCurrent()
        assertEquals(2, refusals.size)
        assertTrue(route.bluetooth.value)
    }

    @Test
    fun aCarAlreadyConnectedIsSeenBeforeTheCallRoutes() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit))
        assertTrue(route().bluetooth.value)
    }

    @Test
    fun theWatchSeesACarConnectAndDropMidCall() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker))
        val route = route()
        route.routing.route(AudioMode.Speaker)
        shadowOf(audio).addAvailableCommunicationDevice(carKit, true)
        assertTrue(route.bluetooth.value)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
        shadowOf(audio).removeAvailableCommunicationDevice(carKit, true)
        assertFalse(route.bluetooth.value)
        assertTrue("bluetooth removed device=bluetooth_sco" in log, "log $log")
    }

    @Test
    fun aCarThatConnectsAfterTheCallEndsIsLeftAlone() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker))
        val route = route()
        route.routing.route(AudioMode.Speaker)
        route.routing.release()
        shadowOf(audio).addAvailableCommunicationDevice(carKit, true)
        assertFalse(route.bluetooth.value)
        assertNull(audio.communicationDevice)
    }

    @Test
    fun aPhoneWithNoEarpieceReportsTheRouteFailedAndKeepsTheSpeaker() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker))
        val routing = routing()
        assertTrue(routing.route(AudioMode.Speaker))
        assertFalse(routing.route(AudioMode.Handset))
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
        assertTrue(log.any { "no handset" in it }, "log $log")
    }

    @Test
    fun droppingTheBluetoothDeviceInUseMovesTheCallToTheOtherOne() {
        val headset = device(AudioDeviceInfo.TYPE_BLE_HEADSET)
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit, headset))
        val route = route()
        route.routing.route(AudioMode.Handset)
        assertEquals(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, audio.communicationDevice?.type)
        shadowOf(audio).removeAvailableCommunicationDevice(carKit, true)
        assertTrue(route.bluetooth.value)
        assertEquals(AudioDeviceInfo.TYPE_BLE_HEADSET, audio.communicationDevice?.type)
    }
}
