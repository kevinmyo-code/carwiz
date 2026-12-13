package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AudioModeSwitchTest {
    private class Parts(scope: TestScope, first: AudioMode = AudioMode.Speaker, missing: Set<AudioMode> = emptySet()) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val routing = FakeAudioRouting(missing)
        val textToSpeech = FakeTextToSpeech(clock, firstAudioMs = listOf(0))
        val speaker = FakeSpeaker(clock)
        var listening = 0
        val microphone = Microphone {
            flow {
                listening++
                try {
                    while (true) {
                        delay(32)
                        emit(AudioWindow(ShortArray(0)))
                    }
                } finally {
                    listening--
                }
            }
        }
        val log = mutableListOf<String>()
        val switch = AudioModeSwitch(first, routing, microphone, textToSpeech, speaker, VoiceLog { log += it })
    }

    @Test
    fun chatOnlyTurnsTheMicrophoneOffAndAVoiceModeTurnsItBackOn() = runTest {
        val parts = Parts(this)
        val heardAtMs = mutableListOf<Long>()
        val hearing = launch { parts.switch.microphone.windows().collect { heardAtMs += parts.clock.nowMs } }
        delay(100)
        parts.switch.switchTo(AudioMode.ChatOnly)
        delay(1)
        assertEquals(0, parts.listening)
        delay(400)
        parts.switch.switchTo(AudioMode.Earpiece)
        delay(100)
        hearing.cancel()
        assertEquals(listOf(32L, 64L, 96L, 533L, 565L, 597L), heardAtMs)
    }

    @Test
    fun inChatOnlyOttoAnswersWithNoTextToSpeechAndPlaysNothing() = runTest {
        val parts = Parts(this, first = AudioMode.ChatOnly)
        val audio = parts.switch.textToSpeech.speak("You have one code.").toList()
        parts.switch.speaker.play(clip("pickup_1"))
        assertEquals(emptyList(), audio)
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played)
        assertFalse(parts.switch.speaker.playing)
    }

    @Test
    fun inAVoiceModeOttoSpeaksThroughTheVendorAndTheSpeaker() = runTest {
        val parts = Parts(this)
        val audio = parts.switch.textToSpeech.speak("You have one code.").toList()
        parts.switch.speaker.play(audio.single())
        assertEquals(listOf("You have one code."), parts.textToSpeech.spoken)
        assertTrue(parts.switch.speaker.playing)
    }

    @Test
    fun switchingToChatOnlyWhileOttoSpeaksSilencesHim() = runTest {
        val parts = Parts(this)
        parts.switch.speaker.play(clip("pickup_1"))
        parts.switch.switchTo(AudioMode.ChatOnly)
        assertFalse(parts.speaker.playing)
    }

    @Test
    fun theRouteFollowsTheModeAndIsReleasedWhenTheCallEnds() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.switchTo(AudioMode.Earpiece)
        parts.switch.switchTo(AudioMode.ChatOnly)
        parts.switch.end()
        assertEquals(listOf(AudioMode.Speaker, AudioMode.Earpiece, AudioMode.ChatOnly, null), parts.routing.routed)
        assertEquals(AudioMode.ChatOnly, parts.switch.mode.value)
    }

    @Test
    fun aModeThePhoneCannotRouteLeavesTheCallInItsOldMode() = runTest {
        val parts = Parts(this, missing = setOf(AudioMode.Earpiece))
        parts.switch.begin()
        parts.switch.switchTo(AudioMode.Earpiece)
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        assertEquals(AudioMode.Speaker, parts.routing.routed.last())
    }

    @Test
    fun aFirstModeThePhoneCannotRouteStartsTheCallInChatOnly() = runTest {
        val parts = Parts(this, first = AudioMode.Earpiece, missing = setOf(AudioMode.Earpiece))
        parts.switch.begin()
        val heard = launch { parts.switch.microphone.windows().collect {} }
        delay(100)
        heard.cancel()
        assertEquals(AudioMode.ChatOnly, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Earpiece, AudioMode.ChatOnly), parts.routing.routed)
        assertEquals(0, parts.listening)
    }

    @Test
    fun aVoiceModeThatCannotBeRoutedKeepsAChatOnlyCallSilent() = runTest {
        val parts = Parts(this, first = AudioMode.ChatOnly, missing = setOf(AudioMode.Speaker))
        parts.switch.begin()
        parts.switch.switchTo(AudioMode.Speaker)
        val heard = launch { parts.switch.microphone.windows().collect {} }
        delay(100)
        heard.cancel()
        assertEquals(AudioMode.ChatOnly, parts.switch.mode.value)
        assertEquals(AudioMode.ChatOnly, parts.routing.routed.last())
        assertEquals(0, parts.listening)
    }

    @Test
    fun afterTheCallEndsAModeSwitchRoutesNothingAndKeepsTheMode() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.end()
        parts.switch.switchTo(AudioMode.Earpiece)
        assertEquals(listOf(AudioMode.Speaker, null), parts.routing.routed)
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
    }

    @Test
    fun aHoldSilencesOttoAndTurnsTheMicOffUntilItIsReleased() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        val heardAtMs = mutableListOf<Long>()
        val hearing = launch { parts.switch.microphone.windows().collect { heardAtMs += parts.clock.nowMs } }
        parts.switch.speaker.play(clip("pickup_1"))
        delay(100)
        parts.switch.hold(HoldCause.LossTransient)
        delay(1)
        assertEquals(0, parts.listening)
        assertFalse(parts.speaker.playing)
        assertEquals(HoldCause.LossTransient, parts.switch.onHold.value)
        assertEquals(emptyList(), parts.switch.textToSpeech.speak("You have one code.").toList())
        parts.switch.speaker.play(clip("pickup_2"))
        assertEquals(listOf("pickup_1"), parts.speaker.played.map { it.what })
        delay(400)
        parts.switch.resume()
        delay(100)
        hearing.cancel()
        assertNull(parts.switch.onHold.value)
        assertEquals(listOf(32L, 64L, 96L, 533L, 565L, 597L), heardAtMs)
        assertEquals(listOf("hold_start reason=loss_transient", "hold_end reason=gain"), parts.log)
    }

    @Test
    fun hangingUpWhileHeldEndsTheHoldAndReleasesTheRoute() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.hold(HoldCause.Loss)
        parts.switch.end()
        assertEquals(listOf("hold_start reason=loss", "hold_end reason=call_end"), parts.log)
        assertEquals(listOf(AudioMode.Speaker, null), parts.routing.routed)
    }

    @Test
    fun aSecondLossWhileHeldStartsNoSecondHold() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.hold(HoldCause.LossTransient)
        parts.switch.hold(HoldCause.Loss)
        assertEquals(HoldCause.Loss, parts.switch.onHold.value)
        parts.switch.resume()
        parts.switch.resume()
        assertEquals(listOf("hold_start reason=loss_transient", "hold_end reason=gain"), parts.log)
    }
}
