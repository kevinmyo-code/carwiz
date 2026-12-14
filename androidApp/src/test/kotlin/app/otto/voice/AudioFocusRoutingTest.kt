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
        val routing = callAudioRouting(app, { log += it }) { true }.routing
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
        val routing = callAudioRouting(app, { log += it }) { true }.routing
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
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        assertFalse(routing.route(AudioMode.Handset))
        assertSame(shadowOf(audio).lastAudioFocusRequest.audioFocusRequest, shadowOf(audio).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun aSwitchThatFailsMidCallKeepsTheFocusTheCallHolds() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        routing.route(AudioMode.Speaker)
        assertFalse(routing.route(AudioMode.Handset))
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
    fun aCallStartedWhileFocusIsRefusedStartsHeldAndRoutesNothing() {
        phoneWithSpeaker()
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        assertTrue(routing.route(AudioMode.Speaker))
        assertTrue(log.any { "result=FAILED" in it }, "log $log")
        assertEquals(CallHold.Held(HoldCause.Refused), routing.holds.value)
        assertNull(audio.communicationDevice)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }

    private fun focusChange(change: Int) {
        ReflectionHelpers.callInstanceMethod<AudioManager.OnAudioFocusChangeListener>(
            shadowOf(audio).lastAudioFocusRequest.audioFocusRequest,
            "getOnAudioFocusChangeListener",
        ).onAudioFocusChange(change)
    }

    @Test
    fun aNavigationPromptThatDucksTheCallIsLoggedAndDoesNotHold() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        routing.route(AudioMode.Speaker)
        focusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)
        assertTrue(log.any { it == "focus changed to loss_transient_can_duck, the call goes on" }, "log $log")
        assertEquals(CallHold.Released, routing.holds.value)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
    }

    @Test
    fun aPhoneCallTakingFocusHoldsTheCallAndItsEndReleasesAndRoutesAgain() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        routing.route(AudioMode.Speaker)
        focusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertEquals(CallHold.Held(HoldCause.LossTransient), routing.holds.value)
        assertNull(audio.communicationDevice)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
        focusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(CallHold.Released, routing.holds.value)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
    }

    @Test
    fun aLastingLossHoldsTheCallToo() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        routing.route(AudioMode.Speaker)
        focusChange(AudioManager.AUDIOFOCUS_LOSS)
        assertEquals(CallHold.Held(HoldCause.Loss), routing.holds.value)
    }

    @Test
    fun focusGrantedAgainAfterChatOnlyReleasesAHold() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        routing.route(AudioMode.Speaker)
        focusChange(AudioManager.AUDIOFOCUS_LOSS)
        routing.route(AudioMode.ChatOnly)
        routing.route(AudioMode.Speaker)
        assertEquals(CallHold.Released, routing.holds.value)
    }

    @Test
    fun tappingAVoiceModeWhileHeldAsksForFocusAgainAndAGrantResumes() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        routing.route(AudioMode.Speaker)
        focusChange(AudioManager.AUDIOFOCUS_LOSS)
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        assertTrue(routing.route(AudioMode.Speaker))
        assertEquals(CallHold.Held(HoldCause.Refused), routing.holds.value)
        assertNull(audio.communicationDevice)
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        routing.route(AudioMode.Speaker)
        assertEquals(CallHold.Released, routing.holds.value)
        assertEquals(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, audio.communicationDevice?.type)
        assertNull(shadowOf(audio).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun aSpeakerTapAfterChatOnlyWhileThePhoneCallLastsStaysHeldAndRoutesNothing() {
        phoneWithSpeaker()
        val routing = callAudioRouting(app, { log += it }) { true }.routing
        routing.route(AudioMode.Speaker)
        focusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        routing.route(AudioMode.ChatOnly)
        shadowOf(audio).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        assertTrue(routing.route(AudioMode.Speaker))
        assertEquals(CallHold.Held(HoldCause.Refused), routing.holds.value)
        assertNull(audio.communicationDevice)
        assertEquals(AudioManager.MODE_NORMAL, audio.mode)
    }
}
