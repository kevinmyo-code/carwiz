package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class VendorHangTest {
    private val clearCodes = ModelEvent.ToolCall("reset_light", emptyMap())

    private data class Vendors(
        val finalTextMs: Long = 200,
        val rounds: List<List<ModelEvent>> = listOf(listOf(ModelEvent.Text("Your car "), ModelEvent.Text("looks fine."))),
        val firstTokenMs: List<Long> = listOf(350),
        val nextTokenMs: Long = 0,
        val toolMs: Long = 12,
        val firstAudioMs: Long = 250,
        val laterAudioMs: List<Long> = emptyList(),
        val turnStartMs: Long = 1_000,
    )

    private class HungCall(scope: TestScope, vendors: Vendors) {
        val marks = RecordedMarks()
        val clock = TestClock(scope.testScheduler.timeSource)
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val speaker = FakeSpeaker(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(30_000)),
            ScriptedTurns(vendors.turnStartMs to TurnEvent.UserStarted(), vendors.turnStartMs + 1_000 to TurnEvent.UserFinished(TurnEndReason.Early)),
            FakeSpeechToText(clock, finalTextMs = listOf(vendors.finalTextMs)),
            ModelAndTools(
                FakeLanguageModel(clock, vendors.rounds, firstTokenMs = vendors.firstTokenMs, nextTokenMs = vendors.nextTokenMs),
                FakeCarTools(mapOf("reset_light" to "cleared"), takesMs = vendors.toolMs),
                KnownIssues(FakeVehicleKnowledge()),
                FakeMemory(),
                timer,
                unusedConsultant,
                {},
                SaveConfirmations(Random(1)),
                unusedFeedback,
                { TimeZone.UTC },
            ),
            SentenceSpeech(FakeTextToSpeech(clock, firstAudioMs = listOf(vendors.firstAudioMs), laterAudioMs = vendors.laterAudioMs), speaker, ClipPicker(FakeClipLibrary(), Random(1)), timer),
            timer,
        )
    }

    private suspend fun TestScope.assertApologisesAndKeepsListening(vendors: Vendors, wait: VendorWait) {
        val call = HungCall(this, vendors)
        var stateAfterTheDeadline: CallState? = null
        launch {
            delay(AFTER_EVERY_DEADLINE_MS)
            stateAfterTheDeadline = call.coordinator.state.value
        }
        call.coordinator.call()
        assertEquals(listOf(TurnMark.TimedOut(wait, wait.limitMs.milliseconds)), call.marks.all<TurnMark.TimedOut>())
        val apologies = FakeClipLibrary.recorded.getValue(ClipKind.Apology).map { it.id }
        assertEquals(1, call.speaker.played.count { it.what in apologies }, "played ${call.speaker.played}")
        assertEquals(CallState.Listening, stateAfterTheDeadline)
    }

    @Test
    fun speechToTextThatNeverSendsTheFinalTextOrAnInterimEndsTheTurnQuietly() = runTest {
        val call = HungCall(this, Vendors(finalTextMs = HANG_MS, turnStartMs = AFTER_OTTOS_OPENING_MS))
        var stateAfterTheDeadline: CallState? = null
        launch {
            delay(AFTER_EVERY_DEADLINE_MS)
            stateAfterTheDeadline = call.coordinator.state.value
        }
        call.coordinator.call()
        assertEquals(listOf(TurnMark.TimedOut(VendorWait.SpeechToTextNoInterim, VendorWait.SpeechToTextNoInterim.limitMs.milliseconds)), call.marks.all<TurnMark.TimedOut>())
        val apologies = FakeClipLibrary.recorded.getValue(ClipKind.Apology).map { it.id }
        assertEquals(0, call.speaker.played.count { it.what in apologies }, "played ${call.speaker.played}")
        assertEquals(CallState.Listening, stateAfterTheDeadline)
    }

    @Test
    fun aModelThatStallsAfterItsFirstTokenGetsAnApology() = runTest {
        assertApologisesAndKeepsListening(Vendors(nextTokenMs = HANG_MS), VendorWait.ModelNextToken)
    }

    @Test
    fun aModelThatHangsInALaterRoundGetsAnApology() = runTest {
        val rounds = listOf(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        assertApologisesAndKeepsListening(Vendors(rounds = rounds, firstTokenMs = listOf(350, HANG_MS)), VendorWait.ModelFirstToken)
    }

    @Test
    fun aToolThatHangsGetsAnApology() = runTest {
        val rounds = listOf(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        assertApologisesAndKeepsListening(Vendors(rounds = rounds, toolMs = HANG_MS), VendorWait.Tool)
    }

    @Test
    fun textToSpeechThatNeverSendsAudioGetsAnApology() = runTest {
        assertApologisesAndKeepsListening(Vendors(firstAudioMs = HANG_MS), VendorWait.TextToSpeechFirstAudio)
    }

    @Test
    fun textToSpeechThatStallsAfterItsFirstAudioGetsAnApology() = runTest {
        assertApologisesAndKeepsListening(Vendors(laterAudioMs = listOf(HANG_MS)), VendorWait.TextToSpeechNextAudio)
    }

    private companion object {
        const val HANG_MS = 25_000L
        const val AFTER_EVERY_DEADLINE_MS = 20_000L
        const val AFTER_OTTOS_OPENING_MS = 4_000L
    }
}
