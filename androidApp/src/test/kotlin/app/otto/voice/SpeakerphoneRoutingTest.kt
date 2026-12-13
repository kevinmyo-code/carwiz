package app.otto.voice

import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Looper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.toJavaDuration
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

    private fun routing() = callAudioRouting(app, { log += it }) { true }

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
        routing.route(AudioMode.Earpiece)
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
        assertTrue(routing.route(AudioMode.Speaker))
        assertFalse(audio.isBluetoothScoOn)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTING)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        assertTrue(audio.isBluetoothScoOn)
        assertFalse(audio.isSpeakerphoneOn)
        assertTrue("route mode=Speaker device=bluetooth_sco sco=connected" in log, "log $log")
        routing.release()
        assertFalse(audio.isBluetoothScoOn)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    @Test
    fun scoThatNeverConnectsFallsBackToTheSpeakerAfterTheWait() {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        routing().route(AudioMode.Speaker)
        shadowOf(Looper.getMainLooper()).idleFor(scoConnectWait.toJavaDuration())
        assertTrue(audio.isSpeakerphoneOn)
        assertFalse(audio.isBluetoothScoOn)
        assertTrue(log.any { it.startsWith("route mode=Speaker device=speaker sco=no_connect_after_ms=") }, "log $log")
    }

    @Test
    fun scoThatDropsWhileConnectingFallsBackToTheSpeaker() {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        routing().route(AudioMode.Speaker)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTING)
        sco(AudioManager.SCO_AUDIO_STATE_DISCONNECTED)
        assertTrue(audio.isSpeakerphoneOn)
        assertTrue("route mode=Speaker device=speaker sco=disconnected" in log, "log $log")
    }

    @Test
    fun aDisconnectLeftOverFromBeforeTheCallIsNotAFailure() {
        sco(AudioManager.SCO_AUDIO_STATE_DISCONNECTED)
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        routing().route(AudioMode.Speaker)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(audio.isSpeakerphoneOn)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        assertTrue(audio.isBluetoothScoOn)
    }

    @Test
    fun aCarThatConnectsAndDropsMidCallMovesTheCallThereAndBack() {
        shadowOf(audio).setOutputDevices(listOf(speaker))
        routing().route(AudioMode.Speaker)
        shadowOf(audio).addOutputDevice(carKit, true)
        sco(AudioManager.SCO_AUDIO_STATE_CONNECTED)
        assertTrue(audio.isBluetoothScoOn)
        shadowOf(audio).removeOutputDevice(carKit, true)
        assertFalse(audio.isBluetoothScoOn)
        assertTrue(audio.isSpeakerphoneOn)
    }

    @Test
    fun aPhoneCallReleasesScoWithoutTurningTheSpeakerOnAndItsEndStartsScoAgain() {
        shadowOf(audio).setOutputDevices(listOf(speaker, carKit))
        routing().route(AudioMode.Speaker)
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
