package app.otto.voice

import android.media.AudioDeviceInfo
import android.media.AudioManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.AudioDeviceInfoBuilder

@RunWith(RobolectricTestRunner::class)
class CallAudioRoutingTest {
    private val audio = RuntimeEnvironment.getApplication().getSystemService(AudioManager::class.java)
    private val log = mutableListOf<String>()
    private var bluetoothAllowed = true

    private fun device(type: Int): AudioDeviceInfo = AudioDeviceInfoBuilder.newBuilder().setType(type).build()

    private fun routing() = callAudioRouting(audio, { log += it }) { bluetoothAllowed }

    private val speaker = device(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
    private val earpiece = device(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)
    private val carKit = device(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)

    @Test
    fun onAndroid12AndLaterSpeakerAndEarpiecePickTheCommunicationDevice() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker))
        val routing = routing()
        routing.route(AudioMode.Speaker)
        assertEquals(AudioManager.MODE_IN_COMMUNICATION, audio.mode)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
        routing.route(AudioMode.Earpiece)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, audio.communicationDevice?.type)
        routing.route(AudioMode.ChatOnly)
        assertNull(audio.communicationDevice)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    fun aHandsFreeCallGoesToTheCarsBluetoothWhenItIsConnected() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit))
        assertTrue(routing().route(AudioMode.Speaker))
        assertEquals(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, audio.communicationDevice?.type)
        assertEquals(AudioManager.MODE_IN_COMMUNICATION, audio.mode)
        assertTrue("route mode=Speaker device=bluetooth_sco ok=true" in log, "log $log")
    }

    @Test
    fun aCarAlreadyHoldingTheCallIsStillLoggedAsTheChosenDevice() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker, carKit))
        audio.setCommunicationDevice(carKit)
        assertTrue(routing().route(AudioMode.Speaker))
        assertTrue("route mode=Speaker device=bluetooth_sco ok=true" in log, "log $log")
    }

    @Test
    fun aBluetoothLeHeadsetCountsAsTheCarsBluetooth() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker, device(AudioDeviceInfo.TYPE_BLE_HEADSET)))
        routing().route(AudioMode.Speaker)
        assertEquals(AudioDeviceInfo.TYPE_BLE_HEADSET, audio.communicationDevice?.type)
    }

    @Test
    fun theEarpieceStaysTheEarpieceWithBluetoothConnected() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker, carKit))
        routing().route(AudioMode.Earpiece)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, audio.communicationDevice?.type)
    }

    @Test
    fun aCallEndsWithTheRouteClearedAfterBluetooth() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker, carKit))
        val routing = routing()
        routing.route(AudioMode.Speaker)
        routing.release()
        assertNull(audio.communicationDevice)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    fun aRefusedRouteIsLoggedWithTheMissingBluetoothPermission() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker, carKit))
        bluetoothAllowed = false
        shadowOf(audio).lockCommunicationDevice(true)
        try {
            assertFalse(routing().route(AudioMode.Speaker))
        } finally {
            shadowOf(audio).lockCommunicationDevice(false)
        }
        assertTrue("route mode=Speaker device=bluetooth_sco ok=false bluetooth_connect=denied" in log, "log $log")
        assertTrue("route mode=Speaker device=speaker ok=false bluetooth_connect=denied" in log, "log $log")
    }

    @Test
    fun aCarThatConnectsMidCallTakesTheCallAndOneThatDropsHandsItBackToTheSpeaker() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(earpiece, speaker))
        val routing = routing()
        routing.route(AudioMode.Speaker)
        shadowOf(audio).addAvailableCommunicationDevice(carKit, true)
        assertEquals(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, audio.communicationDevice?.type)
        shadowOf(audio).removeAvailableCommunicationDevice(carKit, true)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
        assertTrue(log.any { it.startsWith("bluetooth removed device=bluetooth_sco") }, "log $log")
    }

    @Test
    fun aCarThatConnectsAfterTheCallEndsIsLeftAlone() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker))
        val routing = routing()
        routing.route(AudioMode.Speaker)
        routing.release()
        shadowOf(audio).addAvailableCommunicationDevice(carKit, true)
        assertNull(audio.communicationDevice)
    }

    @Test
    fun aPhoneWithNoEarpieceReportsTheRouteFailedAndKeepsTheSpeaker() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(speaker))
        val routing = routing()
        assertTrue(routing.route(AudioMode.Speaker))
        assertFalse(routing.route(AudioMode.Earpiece))
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
        assertTrue(log.any { "no earpiece" in it }, "log $log")
    }

    @Test
    fun beforeAndroid12TheSpeakerphoneSwitchRoutesTheCall() {
        val routing = SpeakerphoneRouting(audio) { log += it }
        assertTrue(routing.route(AudioMode.Speaker))
        assertEquals(AudioManager.MODE_IN_COMMUNICATION, audio.mode)
        assertTrue(audio.isSpeakerphoneOn)
        routing.route(AudioMode.Earpiece)
        assertFalse(audio.isSpeakerphoneOn)
        routing.route(AudioMode.Speaker)
        routing.release()
        assertFalse(audio.isSpeakerphoneOn)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    @Config(sdk = [30])
    fun beforeAndroid12AHandsFreeCallStartsBluetoothScoAndStopsItAtTheEnd() {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        val routing = routing()
        routing.route(AudioMode.Speaker)
        assertTrue(audio.isBluetoothScoOn)
        assertFalse(audio.isSpeakerphoneOn)
        assertTrue("route mode=Speaker device=bluetooth_sco" in log, "log $log")
        routing.release()
        assertFalse(audio.isBluetoothScoOn)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    @Config(sdk = [30])
    fun beforeAndroid12ACarThatDropsMidCallHandsTheCallToTheSpeakerphone() {
        shadowOf(audio).setOutputDevices(listOf(speaker))
        val routing = routing()
        routing.route(AudioMode.Speaker)
        shadowOf(audio).addOutputDevice(carKit, true)
        assertTrue(audio.isBluetoothScoOn)
        shadowOf(audio).removeOutputDevice(carKit, true)
        assertFalse(audio.isBluetoothScoOn)
        assertTrue(audio.isSpeakerphoneOn)
    }
}
