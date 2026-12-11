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
import org.robolectric.shadows.AudioDeviceInfoBuilder

@RunWith(RobolectricTestRunner::class)
class CallAudioRoutingTest {
    private val audio = RuntimeEnvironment.getApplication().getSystemService(AudioManager::class.java)
    private val log = mutableListOf<String>()

    private fun device(type: Int): AudioDeviceInfo = AudioDeviceInfoBuilder.newBuilder().setType(type).build()

    @Test
    fun onAndroid12AndLaterSpeakerAndEarpiecePickTheCommunicationDevice() {
        shadowOf(audio).setAvailableCommunicationDevices(
            listOf(device(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE), device(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)),
        )
        val routing = callAudioRouting(audio) { log += it }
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
    fun aPhoneWithNoEarpieceReportsTheRouteFailedAndKeepsTheSpeaker() {
        shadowOf(audio).setAvailableCommunicationDevices(listOf(device(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)))
        val routing = callAudioRouting(audio) { log += it }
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
}
