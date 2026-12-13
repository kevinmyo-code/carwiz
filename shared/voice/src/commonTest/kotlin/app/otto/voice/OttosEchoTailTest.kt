package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class OttosEchoTailTest {
    private class Call(scope: TestScope, voice: ScriptedVoice, heard: String) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        private val timer = TurnTimer(scope.testScheduler.timeSource, RecordedMarks())
        val answerer = FakeAnswerer(clock, listOf("You have one code."))
        val coordinator = CallCoordinator(
            voice,
            TurnDetector(voice, FakeTurnEndModel(), timer),
            FakeSpeechToText(clock, heard = listOf(heard)),
            answerer,
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            FakeMemory(),
            timer,
        )
    }

    private val ringAndPickup = echo(RING_AND_PICKUP_MS)

    @Test
    fun ottosLastWordHeardBackJustAfterHeGoesQuietIsNotAnswered() = runTest {
        val call = Call(this, ScriptedVoice(ringAndPickup, Heard(320, 0.9f, 4_000), quiet(3_000)), heard = "I")
        call.coordinator.call()
        assertEquals(emptyList(), call.answerer.asked)
    }

    @Test
    fun theUserSpeakingOnceOttosEchoHasDiedAwayIsAnswered() = runTest {
        val call = Call(this, ScriptedVoice(ringAndPickup, quiet(960), speech(800, level = 8_000), quiet(3_000)), heard = QUESTION)
        call.coordinator.call()
        assertEquals(listOf(QUESTION), call.answerer.asked)
    }

    @Test
    fun theUserSpeakingUpTheMomentOttoStopsIsStillAnswered() = runTest {
        val call = Call(this, ScriptedVoice(ringAndPickup, speech(1_200, level = 25_000), quiet(3_000)), heard = QUESTION)
        call.coordinator.call()
        assertEquals(listOf(QUESTION), call.answerer.asked)
    }

    private companion object {
        const val RING_AND_PICKUP_MS = 1_600
        const val QUESTION = "Any codes on my car?"
    }
}
