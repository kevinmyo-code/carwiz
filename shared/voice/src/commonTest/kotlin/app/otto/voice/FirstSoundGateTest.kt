package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class FirstSoundGateTest {
    private class ScriptedCall(scope: TestScope) {
        val marks = RecordedMarks()
        val clock = TestClock(scope.testScheduler.timeSource)
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val voice = ScriptedVoice(quiet(960), speech(1_000), quiet(2_000))
        val speechToText = FakeSpeechToText(clock, warmUpMs = 500, finalTextMs = 200)
        val model = FakeLanguageModel(
            clock,
            listOf(listOf(ModelEvent.Text("You have one code. "), ModelEvent.Text("Want the details?"))),
            warmUpMs = 900,
            firstTokenMs = 350,
        )
        val textToSpeech = FakeTextToSpeech(clock, warmUpMs = 600, firstAudioMs = 250)
        val speaker = FakeSpeaker(clock)
        val coordinator = CallCoordinator(
            voice,
            TurnDetector(voice, FakeTurnEndModel(takesMs = 100, score = 0.97f), timer),
            speechToText,
            ModelAndTools(model, FakeCarTools(emptyMap()), timer),
            SentenceSpeech(textToSpeech, speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer),
            FakeMemory(),
            timer,
        )

        val pickupClip get() = marks.all<TurnMark.Pickup>().single().afterCallStart
        val answerFirstWord get() = marks.all<TurnMark.FirstAudio>().single().afterLastWord
    }

    @Test
    fun ottoHereSoundsBeforeAnyVendorResponds() = runTest {
        val call = ScriptedCall(this)
        call.coordinator.call()
        assertEquals(0L, call.speaker.played.first().atMs)
        assertTrue(Clip(call.speaker.played.first().what) in FakeClipLibrary.recorded.getValue(ClipKind.Pickup))
        val vendorsReady = listOf(call.speechToText.readyAtMs, call.textToSpeech.readyAtMs, call.model.readyAtMs)
        assertTrue(vendorsReady.all { it != null && it > 0 }, "vendors ready at $vendorsReady")
    }

    @Test
    fun firstSoundGateTimesThePickupClipNotTheAnswer() = runTest {
        val call = ScriptedCall(this)
        call.coordinator.call()
        assertTrue(
            call.pickupClip <= PICKUP_CLIP_FIRST_SOUND_BUDGET_MS.milliseconds,
            "pickup clip took ${call.pickupClip}, budget $PICKUP_CLIP_FIRST_SOUND_BUDGET_MS ms",
        )
    }

    @Test
    fun answerFirstWordAfterTheUserStopsIsMeasuredButNotGated() = runTest {
        val call = ScriptedCall(this)
        call.coordinator.call()
        val earlyEnd = 320.milliseconds
        val finalText = 200.milliseconds
        val firstToken = 350.milliseconds
        val firstAudio = 250.milliseconds
        assertEquals(earlyEnd + finalText + firstToken + firstAudio, call.answerFirstWord)
        assertEquals(listOf("You have one code.", "Want the details?"), call.textToSpeech.spoken)
    }
}
