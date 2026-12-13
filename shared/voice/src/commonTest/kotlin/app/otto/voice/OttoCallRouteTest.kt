package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class OttoCallRouteTest {
    @Test
    fun theCallRoutesItsAudioAtTheStartFollowsTheModeAndReleasesItAtTheEnd() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(100)
        parts.call.switchTo(AudioMode.Handset)
        delay(100)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Speaker, AudioMode.Handset, null), parts.routing.routed)
        assertEquals(AudioMode.Handset, parts.call.mode.value)
        assertEquals(CallState.Ended, parts.call.state.value)
        assertEquals(listOf("ring", "pickup"), parts.speaker.played.map { it.what.substringBefore('_') })
        assertEquals(listOf("pickup after_call_start_ms=0", "greeting_heard after_call_start_ms=800"), parts.log.filterNot { it.startsWith("known_issues") })
    }

    @Test
    fun aRouteThatThrowsAtTheStartStillReleasesTheAudio() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, routing = FakeAudioRouting(broken = setOf(AudioMode.Speaker)))
        val failure = assertFailsWith<IllegalStateException> { parts.call.run() }
        assertEquals("route Speaker failed", failure.message)
        assertEquals(listOf(AudioMode.Speaker, null), parts.routing.routed)
    }

    @Test
    fun aCarConnectedAtTheStartTakesTheCallAndOneThatDropsHandsItToTheSpeaker() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, bluetooth = MutableStateFlow(true))
        val calling = launch { parts.call.run() }
        delay(100)
        assertEquals(AudioMode.Handset, parts.call.mode.value)
        parts.bluetooth.value = false
        delay(1)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Handset, AudioMode.Speaker, null), parts.routing.routed)
        assertEquals(AudioMode.Speaker, parts.call.voiceMode.value)
    }

    @Test
    fun aCarThatRefusesTheCallAgainAfterSpeakerOffTurnsTheSpeakerBackOn() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, bluetooth = MutableStateFlow(true))
        val calling = launch { parts.call.run() }
        delay(100)
        parts.refusals.emit(Unit)
        delay(1)
        assertEquals(AudioMode.Speaker, parts.call.mode.value)
        parts.call.switchTo(AudioMode.Handset)
        parts.refusals.emit(Unit)
        delay(1)
        assertEquals(AudioMode.Speaker, parts.call.mode.value)
        calling.cancel()
        calling.join()
        assertEquals(listOf(AudioMode.Handset, AudioMode.Speaker, AudioMode.Handset, AudioMode.Speaker, null), parts.routing.routed)
    }
}
