package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SentenceSpeechToneTest {
    private class Parts(scope: TestScope) {
        val clock = TestClock(scope.testScheduler.timeSource)
        val tts = FakeTextToSpeech(clock)
        val marks = RecordedMarks()
        val speech = SentenceSpeech(tts, FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), TurnTimer(scope.testScheduler.timeSource, marks))
    }

    @Test
    fun everySentenceOfAReplyIsSpokenInTheReplysTone() = runTest {
        val parts = Parts(this)
        parts.speech.speak(replyOf("Your light is o", "n. Let's take a look.", tone = Tone.Concerned)) {}
        assertEquals(listOf("Your light is on." to Tone.Concerned, "Let's take a look." to Tone.Concerned), parts.tts.said)
    }

    @Test
    fun aSentenceKeepsTheToneItStartedInWhenAnAppLineEndsIt() = runTest {
        val parts = Parts(this)
        val reply = flowOf(ReplyText("Checking now.", Tone.Concerned), ReplyText("\n", Tone.Advisor), ReplyText("Hang on, let me look.", Tone.Advisor))
        parts.speech.speak(reply) {}
        assertEquals(listOf("Checking now." to Tone.Concerned, "Hang on, let me look." to Tone.Advisor), parts.tts.said)
    }

    @Test
    fun aRelaxedReplyThatOpensOnSafetyIsSpokenAsTheAdvisorToTheEnd() = runTest {
        val parts = Parts(this)
        parts.speech.speak(replyOf("Pull over when it's sa", "fe. Then we can chat.", tone = Tone.Relaxed)) {}
        assertEquals(listOf("Pull over when it's safe." to Tone.Advisor, "Then we can chat." to Tone.Advisor), parts.tts.said)
        assertEquals(listOf(TurnMark.ToneGuarded(Tone.Relaxed, Tone.Advisor)), parts.marks.all<TurnMark.ToneGuarded>())
    }

    @Test
    fun aLaughingReplyThatNamesADangerLaterFallsBackToTheAdvisorFromThere() = runTest {
        val parts = Parts(this)
        parts.speech.speak(replyOf("Fair enough. Pull over when it's sa", "fe. Then we can chat.", tone = Tone.Laughing)) {}
        assertEquals(listOf("Fair enough." to Tone.Laughing, "Pull over when it's safe." to Tone.Advisor, "Then we can chat." to Tone.Advisor), parts.tts.said)
        assertEquals(listOf(TurnMark.ToneGuarded(Tone.Relaxed, Tone.Advisor)), parts.marks.all<TurnMark.ToneGuarded>())
    }

    @Test
    fun aGladReplyThatOpensOnSafetyIsSpokenAsTheAdvisorToTheEnd() = runTest {
        val parts = Parts(this)
        parts.speech.speak(replyOf("Nice, but the brakes need a look. Go easy.", tone = Tone.Glad)) {}
        assertEquals(listOf("Nice, but the brakes need a look." to Tone.Advisor, "Go easy." to Tone.Advisor), parts.tts.said)
        assertEquals(listOf(TurnMark.ToneGuarded(Tone.Glad, Tone.Advisor)), parts.marks.all<TurnMark.ToneGuarded>())
    }

    @Test
    fun aRelaxedReplyWithNoSafetyWordsMarksNoDrop() = runTest {
        val parts = Parts(this)
        parts.speech.speak(replyOf("Glad it runs well. Have fun.", tone = Tone.Relaxed)) {}
        assertEquals(emptyList(), parts.marks.all<TurnMark.ToneGuarded>())
    }

    @Test
    fun aSpokenLineIsSaidInItsOwnTone() = runTest {
        val parts = Parts(this)
        parts.speech.say(OttoLine.Spoken("Your light is on.", Tone.Concerned)) {}
        assertEquals(listOf("Your light is on." to Tone.Concerned), parts.tts.said)
    }
}
