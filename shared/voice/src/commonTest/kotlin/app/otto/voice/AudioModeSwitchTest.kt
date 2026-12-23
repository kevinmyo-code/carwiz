package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class AudioModeSwitchTest {
    private class Parts(
        scope: TestScope,
        first: AudioMode = AudioMode.Speaker,
        missing: Set<AudioMode> = emptySet(),
        car: Boolean = false,
        laterAudioMs: List<Long> = emptyList(),
    ) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val routing = FakeAudioRouting(missing)
        val textToSpeech = FakeTextToSpeech(clock, firstAudioMs = listOf(0), laterAudioMs = laterAudioMs)
        val speaker = FakeSpeaker(clock)
        var listening = 0
        val microphone = Microphone {
            flow {
                listening++
                try {
                    while (true) {
                        delay(32)
                        emit(AudioWindow(ShortArray(0), ScriptedVoice.capturedNow()))
                    }
                } finally {
                    listening--
                }
            }
        }
        val log = mutableListOf<String>()
        val switch = AudioModeSwitch(first, routing, microphone, textToSpeech, speaker, VoiceLog { log += it }, car)
    }

    @Test
    fun endingTheCallClosesTheVoice() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        assertFalse(parts.textToSpeech.closed)
        parts.switch.end()
        assertTrue(parts.textToSpeech.closed)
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
        parts.switch.switchTo(AudioMode.Handset)
        delay(100)
        hearing.cancel()
        assertEquals(listOf(32L, 64L, 96L, 533L, 565L, 597L), heardAtMs)
    }

    @Test
    fun inChatOnlyOttoAnswersWithNoTextToSpeechAndPlaysNothing() = runTest {
        val parts = Parts(this, first = AudioMode.ChatOnly)
        val audio = parts.switch.textToSpeech.speak("You have one code.", Tone.Advisor).toList()
        parts.switch.speaker.play(clip("pickup_1"))
        assertEquals(emptyList(), audio)
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played)
        assertFalse(parts.switch.speaker.playing)
    }

    @Test
    fun switchingToChatOnlyMidAnswerEndsTheVoiceAfterTheSentenceItIsIn() = runTest {
        val parts = Parts(this)
        val answer = flowOf("One.", "Two.", "Three.")
        val sounds = mutableListOf<SpeechSound>()
        parts.switch.textToSpeech.speak(answer, Tone.Advisor).collect {
            sounds += it
            if (sounds.count { sound -> sound is SpeechSound.Audio } == 2) parts.switch.switchTo(AudioMode.ChatOnly)
        }
        assertEquals(2, sounds.count { it is SpeechSound.Audio })
        assertEquals(listOf("One.", "Two."), parts.textToSpeech.spoken)
    }

    @Test
    fun aSentenceThatBeginsInChatOnlyIsNotHeardFromItsMiddleOnceTheSpeakerIsBack() = runTest {
        val parts = Parts(this, laterAudioMs = listOf(100))
        val answer = flow {
            emit("One.")
            delay(400)
            emit("Two.")
        }
        launch { parts.switch.textToSpeech.speak(answer, Tone.Advisor).collect { if (it is SpeechSound.Audio) parts.switch.speaker.play(it.audio) } }
        delay(200)
        parts.switch.switchTo(AudioMode.ChatOnly)
        delay(350)
        parts.switch.switchTo(AudioMode.Speaker)
        delay(500)
        assertEquals(listOf("One.", "Two."), parts.textToSpeech.spoken)
        assertEquals(listOf(0L, 100L), parts.speaker.played.map { it.atMs })
    }

    @Test
    fun inAVoiceModeOttoSpeaksThroughTheVendorAndTheSpeaker() = runTest {
        val parts = Parts(this)
        val audio = parts.switch.textToSpeech.speak("You have one code.", Tone.Advisor).toList()
        parts.switch.speaker.play(audio.single())
        assertEquals(listOf("You have one code."), parts.textToSpeech.spoken)
        assertTrue(parts.switch.speaker.playing)
    }

    @Test
    fun theVolumeReachesTheSpeakerInEveryModeSoItIsRightWhenOttoTalksAgain() = runTest {
        val parts = Parts(this)
        parts.switch.speaker.volume(0.5f)
        parts.switch.switchTo(AudioMode.ChatOnly)
        parts.switch.speaker.volume(1f)
        assertEquals(listOf(0.5f, 1f), parts.speaker.volumes.map { it.share })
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
        parts.switch.switchTo(AudioMode.Handset)
        parts.switch.switchTo(AudioMode.ChatOnly)
        parts.switch.end()
        assertEquals(listOf(AudioMode.Speaker, AudioMode.Handset, AudioMode.ChatOnly, null), parts.routing.routed)
        assertEquals(AudioMode.ChatOnly, parts.switch.mode.value)
    }

    @Test
    fun aModeThePhoneCannotRouteLeavesTheCallInItsOldMode() = runTest {
        val parts = Parts(this, missing = setOf(AudioMode.Handset))
        parts.switch.begin()
        parts.switch.switchTo(AudioMode.Handset)
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        assertEquals(AudioMode.Speaker, parts.routing.routed.last())
    }

    @Test
    fun aFirstModeThePhoneCannotRouteStartsTheCallInChatOnly() = runTest {
        val parts = Parts(this, first = AudioMode.Handset, missing = setOf(AudioMode.Handset))
        parts.switch.begin()
        val heard = launch { parts.switch.microphone.windows().collect {} }
        delay(100)
        heard.cancel()
        assertEquals(AudioMode.ChatOnly, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Handset, AudioMode.ChatOnly), parts.routing.routed)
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
        parts.switch.switchTo(AudioMode.Handset)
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
        assertEquals(emptyList(), parts.switch.textToSpeech.speak("You have one code.", Tone.Advisor).toList())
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

    @Test
    fun muteTurnsTheMicOffAndOttoKeepsTalking() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        val heardAtMs = mutableListOf<Long>()
        val hearing = launch { parts.switch.microphone.windows().collect { heardAtMs += parts.clock.nowMs } }
        delay(100)
        parts.switch.mute(true)
        delay(1)
        assertEquals(0, parts.listening)
        assertTrue(parts.switch.muted.value)
        val audio = parts.switch.textToSpeech.speak("You have one code.", Tone.Advisor).toList()
        parts.switch.speaker.play(audio.single())
        assertTrue(parts.switch.speaker.playing)
        delay(400)
        parts.switch.mute(false)
        delay(100)
        hearing.cancel()
        assertEquals(listOf(32L, 64L, 96L, 533L, 565L, 597L), heardAtMs)
        assertEquals(listOf("mute_on", "mute_off"), parts.log)
    }

    @Test
    fun muteOutlastsAHoldAndAModeSwitch() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        val hearing = launch { parts.switch.microphone.windows().collect {} }
        parts.switch.mute(true)
        parts.switch.mute(true)
        parts.switch.hold(HoldCause.LossTransient)
        parts.switch.resume()
        parts.switch.switchTo(AudioMode.ChatOnly)
        parts.switch.switchTo(AudioMode.Handset)
        delay(100)
        assertEquals(0, parts.listening)
        hearing.cancel()
        assertTrue(parts.switch.muted.value)
        assertEquals(listOf("mute_on", "hold_start reason=loss_transient", "hold_end reason=gain"), parts.log)
    }

    @Test
    fun afterTheCallEndsMuteChangesNothing() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.end()
        parts.switch.mute(true)
        assertFalse(parts.switch.muted.value)
        assertEquals(emptyList(), parts.log)
    }

    @Test
    fun aVoiceCallStartsOnTheCarWhenItsBluetoothIsUpAndOnTheSpeakerWhenNot() = runTest {
        val inTheCar = Parts(this, car = true)
        inTheCar.switch.begin()
        assertEquals(AudioMode.Handset, inTheCar.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Handset), inTheCar.routing.routed)
        val onThePhone = Parts(this)
        onThePhone.switch.begin()
        assertEquals(AudioMode.Speaker, onThePhone.switch.mode.value)
        val chatting = Parts(this, first = AudioMode.ChatOnly, car = true)
        chatting.switch.begin()
        assertEquals(AudioMode.ChatOnly, chatting.switch.mode.value)
    }

    @Test
    fun aCarThatConnectsMidCallTakesItAndOneThatDropsHandsItBackToTheSpeaker() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.bluetooth(true)
        assertEquals(AudioMode.Handset, parts.switch.mode.value)
        parts.switch.bluetooth(false)
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker, AudioMode.Handset, AudioMode.Speaker), parts.routing.routed)
    }

    @Test
    fun theSpeakerKeptOnInTheCarStaysOnWhenTheCarDrops() = runTest {
        val parts = Parts(this, car = true)
        parts.switch.begin()
        parts.switch.switchTo(AudioMode.Speaker)
        parts.switch.bluetooth(true)
        parts.switch.bluetooth(false)
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Handset, AudioMode.Speaker), parts.routing.routed)
    }

    @Test
    fun aCarThatConnectsWhileOnTheEarpieceIsRoutedToo() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.switchTo(AudioMode.Handset)
        parts.switch.bluetooth(true)
        assertEquals(AudioMode.Handset, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker, AudioMode.Handset, AudioMode.Handset), parts.routing.routed)
    }

    @Test
    fun leavingChatOnlyGoesToTheCarWhenItIsUpAndTheSpeakerWhenNot() = runTest {
        val parts = Parts(this, first = AudioMode.ChatOnly)
        parts.switch.begin()
        assertEquals(AudioMode.Speaker, parts.switch.voiceMode.value)
        parts.switch.bluetooth(true)
        assertEquals(AudioMode.ChatOnly, parts.switch.mode.value)
        assertEquals(AudioMode.Handset, parts.switch.voiceMode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.ChatOnly), parts.routing.routed)
    }

    @Test
    fun aCarThatComesAndGoesDuringAHoldIsRoutedOnlyOnceTheHoldEnds() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.hold(HoldCause.LossTransient)
        parts.switch.bluetooth(true)
        assertEquals(AudioMode.Handset, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker), parts.routing.routed)
        parts.switch.resume()
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker, AudioMode.Handset), parts.routing.routed)
        parts.switch.hold(HoldCause.LossTransient)
        parts.switch.resume()
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker, AudioMode.Handset), parts.routing.routed)
    }

    @Test
    fun aCarThatRefusesTheCallPutsTheSpeakerOnEachTime() = runTest {
        val parts = Parts(this, car = true)
        parts.switch.begin()
        parts.switch.bluetoothRefused()
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        parts.switch.switchTo(AudioMode.Handset)
        parts.switch.bluetoothRefused()
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Handset, AudioMode.Speaker, AudioMode.Handset, AudioMode.Speaker), parts.routing.routed)
    }

    @Test
    fun aRefusalOffTheHandsetChangesNothing() = runTest {
        val parts = Parts(this)
        parts.switch.begin()
        parts.switch.bluetoothRefused()
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Speaker), parts.routing.routed)
    }

    @Test
    fun aRefusalDuringAHoldIsRoutedWhenTheHoldEnds() = runTest {
        val parts = Parts(this, car = true)
        parts.switch.begin()
        parts.switch.hold(HoldCause.LossTransient)
        parts.switch.bluetoothRefused()
        assertEquals(AudioMode.Speaker, parts.switch.mode.value)
        assertEquals(listOf<AudioMode?>(AudioMode.Handset), parts.routing.routed)
        parts.switch.resume()
        assertEquals(listOf<AudioMode?>(AudioMode.Handset, AudioMode.Speaker), parts.routing.routed)
    }
}
