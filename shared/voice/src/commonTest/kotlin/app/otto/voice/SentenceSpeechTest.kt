package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.random.Random
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SentenceSpeechTest {
    private val marks = RecordedMarks()

    private class Parts(val timer: TurnTimer, val tts: FakeTextToSpeech, val speaker: FakeSpeaker) {
        val speech = SentenceSpeech(tts, speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer)
    }

    private fun TestScope.parts(): Parts {
        val clock = TestClock(testScheduler.timeSource)
        return Parts(TurnTimer(testScheduler.timeSource, marks), FakeTextToSpeech(clock), FakeSpeaker(clock))
    }

    @Test
    fun pickingUpPlaysARecordedOttoHereAtOnceAndMarksIt() = runTest {
        val parts = parts()
        parts.timer.callStarted()
        parts.speech.pickUp()
        val played = parts.speaker.played.single()
        assertEquals(0L, played.atMs)
        assertTrue(Clip(played.what) in FakeClipLibrary.recorded.getValue(ClipKind.Pickup), "played $played")
        assertEquals(listOf<TurnMark>(TurnMark.Pickup(0.milliseconds)), marks.marks)
    }

    @Test
    fun theNextPickupIsADifferentVariant() = runTest {
        val parts = parts()
        parts.timer.callStarted()
        repeat(2) { parts.speech.pickUp() }
        val (first, second) = parts.speaker.played.map { it.what }
        assertNotEquals(first, second)
    }

    @Test
    fun eachSentenceIsSpokenAsSoonAsItIsWhole() = runTest {
        val parts = parts()
        parts.speech.speak(flowOf("You have one co", "de. It is P0420. Want the", " details?")) {}
        assertEquals(listOf("You have one code.", "It is P0420.", "Want the details?"), parts.tts.spoken)
        assertEquals(listOf(250L, 500L, 750L), parts.speaker.played.map { it.atMs })
    }

    @Test
    fun eachPieceOfReplyAudioIsReportedAsItReachesTheSpeaker() = runTest {
        val parts = parts()
        val reportedAtMs = mutableListOf<Long>()
        parts.speech.speak(flowOf("One. Two.")) { reportedAtMs += parts.speaker.played.last().atMs }
        assertEquals(listOf(250L, 500L), reportedAtMs)
    }

    @Test
    fun theFirstAnswerAudioIsMarkedOnceFromTheUsersLastWord() = runTest {
        val parts = parts()
        parts.timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        parts.speech.speak(flowOf("One. Two.")) {}
        assertEquals(listOf(TurnMark.FirstAudio(550.milliseconds)), marks.all<TurnMark.FirstAudio>())
    }

    @Test
    fun stoppingAfterABargeInSilencesTheSpeakerAndMarksTheStop() = runTest {
        val parts = parts()
        parts.speaker.play(Clip("pickup_1"))
        parts.timer.bargeInHeard()
        parts.speech.stop()
        assertFalse(parts.speech.playing)
        assertEquals(listOf<TurnMark>(TurnMark.BargeInStop(0.milliseconds)), marks.marks)
    }
}
