package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class BrokenVoiceHistoryTest {
    private class VoiceThatBreaksAt(private val broken: String) : TextToSpeech {
        override suspend fun warmUp() = Unit

        override fun close() = Unit

        override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = flow {
            sentences.collect { sentence ->
                delay(200)
                if (sentence.trim() == broken) error("socket closed")
                emit(SpeechSound.Audio(ReplyAudio(ShortArray(2_400) { 8_000 })))
                emit(SpeechSound.SentenceEnd)
            }
        }
    }

    private suspend fun TestScope.historyAfterAVoiceThatBreaksAt(sentence: String): List<ModelMessage> {
        val clock = TestClock(testScheduler.timeSource)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text("You have one code. "), ModelEvent.Text("Stop driving it now.")), listOf(ModelEvent.Text("Okay."))))
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val brain = ModelAndTools(model, FakeCarTools(snapshot = gtiWithACatalystCode), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, VoiceLog {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            12_000L to TurnEvent.UserStarted(),
            13_000L to TurnEvent.UserFinished(TurnEndReason.Early),
        )
        val speech = SentenceSpeech(VoiceThatBreaksAt(sentence), FakeSpeaker(clock), ClipPicker(FakeClipLibrary(), Random(1)), timer)
        val coordinator = CallCoordinator(ScriptedVoice(quiet(20_000)), turns, FakeSpeechToText(clock, heard = listOf("Any codes?", "What was that?")), brain, speech, timer)
        val calling = launch { coordinator.call() }
        delay(18_000)
        calling.cancel()
        calling.join()
        return model.asked.last().conversation.dropWhile { it != ModelMessage.UserSaid("Any codes?") }
    }

    @Test
    fun onlyTheSentencesTheVoiceSaidBeforeItBrokeStayInTheHistory() = runTest {
        val history = historyAfterAVoiceThatBreaksAt("Stop driving it now.")
        assertEquals(listOf("You have one code."), history.filterIsInstance<ModelMessage.OttoSaid>().map { it.text.trim() })
    }

    @Test
    fun anAnswerTheVoiceNeverStartedIsNotInTheHistory() = runTest {
        val history = historyAfterAVoiceThatBreaksAt("You have one code.")
        assertTrue(history.none { it is ModelMessage.OttoSaid }, "history $history")
        assertEquals(ModelMessage.UserSaid("What was that?"), history.last())
    }
}
