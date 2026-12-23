package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class QuietNodsTest {
    @Test
    fun afterTwoQuietNodsInWordsOttoUsesTooTheUserCanStillStopHim() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val words = WordsSoFar()
        val nod = speech(352, level = QUIET_USER)
        val voice = ScriptedVoice(
            echo(1_600), quiet(960), speech(800), quiet(5_600), nod, quiet(2_656), nod, quiet(2_656), speech(1_504, level = QUIET_USER), quiet(6_000),
        )
        val answerer = FakeAnswerer(clock, listOf("Right, so one coil is worn. ", "That cylinder misses when it's cold. ", "It's cheap to swap. ", "Unplug it and pull it out. ", "Push the new one in."))
        val coordinator = CallCoordinator(
            voice,
            TurnDetector(voice, FakeTurnEndModel(), timer, words = words),
            FakeSpeechToText(clock, heard = listOf(QUESTION, "Right.", "Right.", SAFE)),
            answerer,
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock, audioMs = 3_000), ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
            words = words,
        )
        coordinator.call()
        assertEquals(listOf(QUESTION, SAFE), answerer.asked)
    }

    private companion object {
        const val QUIET_USER = 5_000
        const val QUESTION = "Why does it shake?"
        const val SAFE = "Is it safe to drive?"
    }
}
