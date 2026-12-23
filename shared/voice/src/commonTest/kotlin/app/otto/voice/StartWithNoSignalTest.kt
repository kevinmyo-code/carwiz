package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class StartWithNoSignalTest {
    private class NoSignal : Exception("Unable to resolve host")

    private class Call(scope: TestScope, private val signalFromMs: Long, turns: TurnDetection = ScriptedTurns()) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        private val ears = FakeSpeechToText(clock)
        private val voice = FakeTextToSpeech(clock)
        val speaker = FakeSpeaker(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(7_000)),
            turns,
            object : SpeechToText by ears {
                override suspend fun warmUp() {
                    needSignal()
                    ears.warmUp()
                }
            },
            ModelAndTools(
                FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(ANSWER)))),
                FakeCarTools(snapshot = gtiWithACatalystCode),
                KnownIssues(FakeVehicleKnowledge()),
                FakeMemory(),
                timer,
                unusedConsultant,
                {},
                SaveConfirmations(Random(1)),
                unusedFeedback,
                { TimeZone.UTC },
            ),
            SentenceSpeech(
                object : TextToSpeech by voice {
                    override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = voice.speak(sentences, tone).onStart { needSignal() }
                },
                speaker,
                ClipPicker(FakeClipLibrary(), Random(1)),
                timer,
            ),
            timer,
        )

        fun ottoSaid(): List<String> = coordinator.transcript.value.filter { it.who == TranscriptLine.Who.Otto }.map { it.text }

        private fun needSignal() {
            if (clock.nowMs < signalFromMs) throw NoSignal()
        }
    }

    private val aQuestion = ScriptedTurns(4_000L to TurnEvent.UserStarted(), 5_000L to TurnEvent.UserFinished(TurnEndReason.Early))

    @Test
    fun theFirstAnswerComesAsFastAsOnACallThatHadSignalAllAlong() = runTest {
        val steady = Call(this, signalFromMs = 0, aQuestion).also { it.coordinator.call() }
        val recovered = Call(this, signalFromMs = 300, aQuestion).also { it.coordinator.call() }
        assertEquals(ANSWER, steady.ottoSaid().last())
        assertEquals(ANSWER, recovered.ottoSaid().last())
        assertEquals(steady.speaker.played.last(), recovered.speaker.played.last())
        assertEquals(emptyList(), recovered.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun theOpeningQuestionIsAskedOnceTheSignalIsBack() = runTest {
        val call = Call(this, signalFromMs = 300)
        call.coordinator.call()
        val opening = call.ottoSaid()
        assertEquals(2, opening.size, "said $opening")
        assertTrue(opening.last() in SpokenGreetings.followUps(Opening.UserLeads(car = "GTI")).map { it.words }, "followed with ${opening.last()}")
        assertEquals(emptyList(), call.marks.all<TurnMark.OpeningSkipped>())
    }

    @Test
    fun anOpeningQuestionWhoseSignalComesBackTooLateIsLeftOut() = runTest {
        val call = Call(this, signalFromMs = 4_000)
        call.coordinator.call()
        assertEquals(1, call.ottoSaid().size)
        assertEquals(listOf(TurnMark.FollowUpMissed(CallLines.FOLLOW_UP_WINDOW)), call.marks.all<TurnMark.FollowUpMissed>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ApologyPlayed>())
    }

    @Test
    fun aSignalThatStaysAwayGetsOneApology() = runTest {
        val call = Call(this, signalFromMs = Long.MAX_VALUE)
        call.coordinator.call()
        assertEquals(listOf(TurnMark.ApologyPlayed(ApologyReason.Vendor(VendorWait.WarmUp))), call.marks.all<TurnMark.ApologyPlayed>())
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    private companion object {
        const val ANSWER = "You have one code."
    }
}
