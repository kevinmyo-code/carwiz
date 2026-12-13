package app.otto.voice

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.AudioDeviceInfoBuilder
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class AudioFocusRoutingTest {
    private val app = RuntimeEnvironment.getApplication()
    private val audio = app.getSystemService(AudioManager::class.java)
    private val log = mutableListOf<String>()

    private fun phoneWithSpeaker() = shadowOf(audio).setAvailableCommunicationDevices(
        listOf(AudioDeviceInfoBuilder.newBuilder().setType(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER).build()),
    )

    @Test
    fun aSpokenCallTakesTransientVoiceFocusSoMusicPausesAndGivesItBackAtTheEnd() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }
        routing.route(AudioMode.Speaker)
        val taken = shadowOf(audio).lastAudioFocusRequest.audioFocusRequest
        assertEquals(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT, taken.focusGain)
        assertEquals(AudioAttributes.USAGE_VOICE_COMMUNICATION, taken.audioAttributes.usage)
        assertNull(shadowOf(audio).lastAbandonedAudioFocusRequest)
        routing.release()
        assertSame(taken, shadowOf(audio).lastAbandonedAudioFocusRequest)
        assertTrue(log.any { it == "focus gain=transient result=granted" }, "log $log")
    }

    @Test
    fun aChatOnlyCallNeverTakesFocusAndSwitchingToChatGivesItBack() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }
        routing.route(AudioMode.ChatOnly)
        assertNull(shadowOf(audio).lastAudioFocusRequest)
        routing.route(AudioMode.Speaker)
        val taken = shadowOf(audio).lastAudioFocusRequest.audioFocusRequest
        routing.route(AudioMode.ChatOnly)
        assertSame(taken, shadowOf(audio).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun theCallTakesFocusBeforeItRoutesSoMusicNeverPlaysOverTheCallRoute() {
        var focusAtRoute: AudioFocusRequest? = null
        val watching = object : AudioRouting {
            override fun route(mode: AudioMode): Boolean {
                focusAtRoute = shadowOf(audio).lastAudioFocusRequest?.audioFocusRequest
                return true
            }

            override fun release() = Unit
        }
        AudioFocusRouting(watching, audio) { log += it }.route(AudioMode.Speaker)
        assertEquals(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT, focusAtRoute?.focusGain)
    }

    @Test
    fun aFirstRouteThatFailsGivesTheFocusBack() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }
        assertFalse(routing.route(AudioMode.Earpiece))
        assertSame(shadowOf(audio).lastAudioFocusRequest.audioFocusRequest, shadowOf(audio).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun aSwitchThatFailsMidCallKeepsTheFocusTheCallHolds() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }
        routing.route(AudioMode.Speaker)
        assertFalse(routing.route(AudioMode.Earpiece))
        assertNull(shadowOf(audio).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun theCallGivesFocusBackEvenWhenReleasingTheRouteFails() {
        val broken = object : AudioRouting {
            override fun route(mode: AudioMode) = true

            override fun release() = error("route release failed")
        }
        val routing = AudioFocusRouting(broken, audio) { log += it }
        routing.route(AudioMode.Speaker)
        assertFailsWith<IllegalStateException> { routing.release() }
        assertSame(shadowOf(audio).lastAudioFocusRequest.audioFocusRequest, shadowOf(audio).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun aRefusedFocusIsLoggedLoudlyAndTheCallStillRoutes() {
        phoneWithSpeaker()
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val routing = callAudioRouting(app, { log += it }) { true }
        assertTrue(routing.route(AudioMode.Speaker))
        assertTrue(log.any { "result=FAILED" in it }, "log $log")
    }

    @Test
    fun losingFocusMidCallIsLoggedAndTheCallGoesOn() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }
        routing.route(AudioMode.Speaker)
        val listener = ReflectionHelpers.callInstanceMethod<AudioManager.OnAudioFocusChangeListener>(
            shadowOf(audio).lastAudioFocusRequest.audioFocusRequest,
            "getOnAudioFocusChangeListener",
        )
        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertTrue(log.any { it == "focus changed to loss_transient, the call goes on" }, "log $log")
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
    }
}
