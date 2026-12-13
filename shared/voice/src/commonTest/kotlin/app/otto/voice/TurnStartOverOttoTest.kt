package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

internal class TurnStartOverOttoTest {
    private class Call(
        val scope: TestScope,
        turns: TurnDetection,
        heard: List<String>,
        reply: List<String> = listOf("You have one code. ", "It is P0420."),
        perPieceMs: Long = 1_000,
        clips: ClipLibrary = FakeClipLibrary(),
        firstAudioMs: List<Long> = listOf(250),
    ) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        private val speechToText = FakeSpeechToText(clock, heard = heard)
        val answerer = FakeAnswerer(clock, reply, perPieceMs = perPieceMs)
        val textToSpeech = FakeTextToSpeech(clock, firstAudioMs = firstAudioMs)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(8_000)),
            turns,
            speechToText,
            answerer,
            SentenceSpeech(textToSpeech, FakeSpeaker(clock), ClipPicker(clips, Random(1)), timer),
            FakeMemory(),
            timer,
        )

        fun wordsAt(atMs: Long, words: String) = scope.launch {
            delay(atMs - clock.nowMs)
            speechToText.heardSoFar.emit(words)
        }

        fun stateAt(atMs: Long): List<CallState> {
            val seen = mutableListOf<CallState>()
            scope.launch {
                delay(atMs - clock.nowMs)
                seen += coordinator.state.value
            }
            return seen
        }

        fun transcript() = coordinator.transcript.value.untimed()
    }

    private fun turns(vararg startAndEndMs: Pair<Long, Long>) = ScriptedTurns(
        *startAndEndMs.flatMap { (start, end) -> listOf(start to TurnEvent.UserStarted, end to TurnEvent.UserFinished(TurnEndReason.Early)) }.toTypedArray(),
    )

    @Test
    fun aTurnStartThatHearsNoWordsWhileOttoThinksLeavesTheReplyWhole() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_600L to 3_000L), heard = listOf(QUESTION, ""))
        val during = call.stateAt(2_700)
        call.coordinator.call()
        assertEquals(listOf(CallState.Thinking), during)
        assertEquals(listOf("You have one code.", "It is P0420."), call.textToSpeech.spoken)
        assertEquals(listOf(otto(PICKUP), user(QUESTION), otto(REPLY)), call.transcript())
        assertEquals(emptyList(), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
        assertEquals(listOf(QUESTION), call.answerer.asked)
    }

    @Test
    fun aTurnStartThatHearsNoWordsWhileOttoSpeaksLeavesTheReplyWhole() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 3_500L to 3_900L), heard = listOf(QUESTION, ""))
        val during = call.stateAt(3_600)
        call.coordinator.call()
        assertEquals(listOf(CallState.Speaking), during)
        assertEquals(listOf("You have one code.", "It is P0420."), call.textToSpeech.spoken)
        assertEquals(listOf(otto(PICKUP), user(QUESTION), otto(REPLY)), call.transcript())
        assertEquals(emptyList(), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun aTurnStartThatHearsNoWordsWhileTheGreetingIsFetchedLeavesTheGreetingWhole() = runTest {
        val unrecorded = FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup)
        val call = Call(this, turns(400L to 800L), heard = listOf(""), clips = unrecorded, firstAudioMs = listOf(1_200))
        call.coordinator.call()
        val greeting = call.textToSpeech.spoken.joinToString(" ")
        assertEquals(listOf(otto(greeting)), call.transcript())
        assertEquals(emptyList(), call.marks.all<TurnMark.GreetingCut>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun wordsHeardWhileOttoSpeaksCutTheReplyAndTheTranscriptKeepsOnlyWhatWasSpoken() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_900L to 3_400L), heard = listOf(QUESTION, FOLLOW_UP), reply = listOf("One. ", "Two. ", "Three."), perPieceMs = 300)
        call.wordsAt(2_950, "Is it")
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.TurnStart, shownChars = "One. Two. ".length, spokenChars = "One.".length)), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(
            listOf(otto(PICKUP), user(QUESTION), otto("One."), user(FOLLOW_UP), otto("One. Two. Three.")),
            call.transcript(),
        )
        assertEquals(listOf(QUESTION, FOLLOW_UP), call.answerer.asked)
    }

    @Test
    fun finalWordsHeardWhileOttoThinksCutTheReplyAndItsUnspokenTextLeavesTheTranscript() = runTest {
        val call = Call(this, turns(1_000L to 2_000L, 2_600L to 3_100L), heard = listOf(QUESTION, FOLLOW_UP))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ReplyCut(CutReason.TurnStart, shownChars = "You have one code. ".length, spokenChars = 0)), call.marks.all<TurnMark.ReplyCut>())
        assertEquals(listOf(otto(PICKUP), user(QUESTION), user(FOLLOW_UP), otto(REPLY)), call.transcript())
        assertEquals(listOf(QUESTION, FOLLOW_UP), call.answerer.asked)
    }

    private fun user(text: String) = TranscriptLine(TranscriptLine.Who.User, text)

    private fun otto(text: String) = TranscriptLine(TranscriptLine.Who.Otto, text)

    private companion object {
        const val QUESTION = "Any codes on my car?"
        const val FOLLOW_UP = "Is it safe to drive?"
        const val REPLY = "You have one code. It is P0420."
        const val PICKUP = "Otto says pickup_1"
    }
}
