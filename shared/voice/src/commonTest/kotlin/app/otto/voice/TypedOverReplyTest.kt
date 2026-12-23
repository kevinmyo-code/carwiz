package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone

class TypedOverReplyTest {
    private class SlowToCloseModel(private val scope: TestScope, private val answer: List<String>, private val pieceMs: Long, private val closesInMs: Long) : LanguageModel {
        val asked = mutableListOf<ModelRequest>()
        val askedAtMs = mutableListOf<Long>()

        override suspend fun warmUp() = Unit

        override suspend fun prime(start: PromptStart) = Unit

        override fun stream(request: ModelRequest): Flow<ModelEvent> = flow {
            asked += request
            askedAtMs += scope.testScheduler.currentTime
            try {
                for (part in if (asked.size == 1) answer else listOf(SHORT_ANSWER.text)) {
                    emit(ModelEvent.Text(part))
                    delay(pieceMs)
                }
            } finally {
                withContext(NonCancellable) { delay(closesInMs) }
            }
        }.flowOn(StandardTestDispatcher(scope.testScheduler, "network"))
    }

    private class Typed(val second: List<ModelMessage>, val third: List<ModelMessage>, val waitedMs: Long, val firstAnswerShown: String, val cards: List<CallCard>)

    private suspend fun TestScope.typedOver(mode: AudioMode, answer: List<String> = PARTS, pieceMs: Long = 400, closesInMs: Long = 5, typedAfterMs: Long = 2_200): Typed {
        val clock = TestClock(testScheduler.timeSource)
        val model = SlowToCloseModel(this, answer, pieceMs, closesInMs)
        val call = OttoCall(
            mode,
            CallAudio(Microphone { emptyFlow() }, FakeSpeaker(clock), FakeAudioRouting(), MutableStateFlow(CallHold.Released)),
            VoiceVendors(FakeSpeechToText(clock), model, FakeTextToSpeech(clock), ScriptedVoice(), FakeTurnEndModel(), unusedConsultant, unusedFeedbackBox),
            ClipPicker(FakeClipLibrary(), Random(1)),
            FakeCarTools(snapshot = gtiWithACatalystCode),
            noGuestReads,
            FakeVehicleKnowledge(),
            FakeMemory(),
            CallLog(VoiceLog { }),
            { TimeZone.UTC },
            testScheduler.timeSource,
        )
        val calling = launch { call.run() }
        delay(5_000)
        call.type(FIRST.text)
        delay(typedAfterMs)
        call.type(SECOND.text)
        val typedAtMs = testScheduler.currentTime
        delay(12_000)
        val cards = call.deck.value.cards
        call.type(THIRD.text)
        delay(6_000)
        calling.cancel()
        calling.join()
        val answers = call.transcript.value.dropWhile { it.text != FIRST.text }.filter { it.who == TranscriptLine.Who.Otto }
        return Typed(model.asked[1].sinceTheFirstQuestion(), model.asked[2].sinceTheFirstQuestion(), model.askedAtMs[1] - typedAtMs, answers.first().text, cards)
    }

    private fun ModelRequest.sinceTheFirstQuestion() = conversation.dropWhile { it != FIRST }

    private fun written(parts: Int) = ModelMessage.OttoSaid(PARTS.take(parts).joinToString(""))

    private fun spoken(parts: Int) = ModelMessage.OttoSaid(written(parts).text.trimEnd())

    @Test
    fun aQuestionTypedOverAWrittenReplyIsAskedAfterTheWordsOnTheScreen() = runTest {
        val typed = typedOver(AudioMode.ChatOnly)
        assertEquals(written(6).text, typed.firstAnswerShown)
        assertEquals(listOf(FIRST, written(6), SECOND), typed.second)
        assertEquals(listOf(FIRST, written(6), SECOND, SHORT_ANSWER, THIRD), typed.third)
    }

    @Test
    fun aQuestionTypedOverASpokenReplyIsAskedAfterTheSpokenWordsOnly() = runTest {
        val typed = typedOver(AudioMode.Speaker)
        assertEquals(listOf(FIRST, spoken(4), SECOND), typed.second)
        assertEquals(listOf(FIRST, spoken(4), SECOND, SHORT_ANSWER, THIRD), typed.third)
    }

    @Test
    fun aQuestionTypedWhileAFinishedReplyStillPlaysIsAskedAfterTheSpokenWordsOnly() = runTest {
        val typed = typedOver(AudioMode.Speaker, pieceMs = 0, typedAfterMs = 3_000)
        assertEquals(listOf(FIRST, spoken(6), SECOND), typed.second)
        assertEquals(spoken(6).text, typed.firstAnswerShown)
    }

    @Test
    fun aQuestionTypedOverAReplyNeverWaitsForTheOldAnswerToClose() = runTest {
        for ((mode, got) in listOf(AudioMode.ChatOnly to written(6), AudioMode.Speaker to spoken(4))) {
            val typed = typedOver(mode, closesInMs = 3_000)
            assertEquals(0, typed.waitedMs, "$mode")
            assertEquals(listOf(FIRST, got, SECOND), typed.second, "$mode")
        }
    }

    @Test
    fun aCodeInAReplyThatWasTypedOverShowsItsCardOnlyWhenTheUserGotIt() = runTest {
        val namesACode = listOf("P0420 is stored. ", "It is old.")
        assertEquals(emptyList(), typedOver(AudioMode.Speaker, namesACode, typedAfterMs = 100).cards)
        assertEquals(1, typedOver(AudioMode.ChatOnly, namesACode, typedAfterMs = 100).cards.size)
    }

    @Test
    fun aMessageTypedOverStillThereLeavesThatLineOnTheScreen() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, talkLedger = TalkLedger { _, _ -> })
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("Any codes?")
        delay(5_000)
        val answered = parts.call.transcript.value
        while (parts.call.transcript.value == answered) delay(100)
        val asked = parts.call.transcript.value
        assertTrue(parts.speaker.playing)
        parts.call.type("Yes, hang on.")
        delay(100)
        assertEquals(asked, parts.call.transcript.value.take(asked.size))
        calling.cancel()
        calling.join()
    }

    private companion object {
        val FIRST = ModelMessage.UserSaid("First question?")
        val SECOND = ModelMessage.UserSaid("What does that last part mean?")
        val THIRD = ModelMessage.UserSaid("Third question?")
        val PARTS = (1..8).map { "Part $it of it. " }
        val SHORT_ANSWER = ModelMessage.OttoSaid("Sure, that is the last part.")
    }
}
