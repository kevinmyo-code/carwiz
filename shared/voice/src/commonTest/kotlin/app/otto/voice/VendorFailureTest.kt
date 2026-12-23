package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class VendorFailureTest {
    private class Refused : Exception("server_error_unavailable")

    private data class Breaks(
        val warmUp: Boolean = false,
        val speechToText: Boolean = false,
        val model: Boolean = false,
        val modelMidSentence: Boolean = false,
        val modelKeepsCallingTools: Boolean = false,
        val textToSpeech: Boolean = false,
        val speaker: Boolean = false,
        val firstWarmUp: Boolean = false,
        val retryLosesTheWords: Boolean = false,
        val interimBeforeFailure: Boolean = false,
        val heardText: String? = null,
        val modelRounds: List<List<ModelEvent>>? = null,
    )

    private class BrokenCall(scope: TestScope, breaks: Breaks) {
        val marks = RecordedMarks()
        val clock = TestClock(scope.testScheduler.timeSource)
        val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val speaker = FakeSpeaker(clock)
        val heard = FakeSpeechToText(clock, heard = listOf(breaks.heardText ?: "Any codes on my car?"))
        var turnsEnded = 0
        private var warmUps = 0
        val model = FakeLanguageModel(clock, breaks.modelRounds ?: listOf(listOf(ModelEvent.Text("Your car looks fine."))))
        private val toolCaller = FakeLanguageModel(clock, listOf(listOf(readFrame)))
        val voice = FakeTextToSpeech(clock)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(30_000)),
            ScriptedTurns(4_000L to TurnEvent.UserStarted(), 5_000L to TurnEvent.UserFinished(TurnEndReason.Early)),
            object : SpeechToText by heard {
                override suspend fun warmUp() = if (breaks.warmUp || (breaks.firstWarmUp && warmUps++ == 0)) throw Refused() else heard.warmUp()

                override suspend fun finishTurn(soFar: (String) -> Unit, steps: (SpeechToTextStep) -> Unit): String {
                    turnsEnded++
                    if (breaks.interimBeforeFailure) steps(SpeechToTextStep.Interim(1))
                    if (breaks.speechToText) throw Refused()
                    val words = heard.finishTurn(soFar, steps)
                    return if (breaks.retryLosesTheWords && warmUps > 1) "" else words
                }
            },
            ModelAndTools(
                object : LanguageModel by model {
                    override fun stream(request: ModelRequest): Flow<ModelEvent> = when {
                        breaks.model -> refusing()
                        breaks.modelMidSentence -> flow {
                            emit(ModelEvent.Text("Your car has one code, and "))
                            delay(ReplySentences.WRITING_STALL * 2)
                            throw Refused()
                        }
                        breaks.modelKeepsCallingTools -> toolCaller.stream(request)
                        else -> model.stream(request)
                    }
                },
                FakeCarTools(mapOf(readFrame.name to "no frame stored")),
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
                    override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = if (breaks.textToSpeech) refusing() else voice.speak(sentences, tone)
                },
                object : Speaker by speaker {
                    override fun play(audio: ReplyAudio) = if (breaks.speaker) throw IllegalStateException("the speaker failed") else speaker.play(audio)
                },
                ClipPicker(FakeClipLibrary(), Random(1)),
                timer,
            ),
            timer,
        )

        fun apologies(): Int {
            val apologies = FakeClipLibrary.recorded.getValue(ClipKind.Apology).map { it.id }
            return speaker.played.count { it.what in apologies }
        }

        private fun <T> refusing(): Flow<T> = flow {
            delay(100)
            throw Refused()
        }
    }

    private suspend fun TestScope.assertApologisesAndKeepsListening(breaks: Breaks, wait: VendorWait) {
        val call = BrokenCall(this, breaks)
        var stateAfterTheFailure: CallState? = null
        launch {
            delay(AFTER_THE_TURN_MS)
            stateAfterTheFailure = call.coordinator.state.value
        }
        call.coordinator.call()
        assertEquals(wait, call.marks.all<TurnMark.VendorFailed>().first().wait)
        val apologies = FakeClipLibrary.recorded.getValue(ClipKind.Apology).map { it.id }
        assertEquals(true, call.speaker.played.any { it.what in apologies }, "played ${call.speaker.played}")
        assertEquals(CallState.Listening, stateAfterTheFailure)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aWarmUpThatFailsGetsAnApologyAndTheCallGoesOn() = runTest {
        assertApologisesAndKeepsListening(Breaks(warmUp = true), VendorWait.WarmUp)
    }

    @Test
    fun speechToTextThatFailsAfterItHeardWordsGetsAnApology() = runTest {
        assertApologisesAndKeepsListening(Breaks(speechToText = true, interimBeforeFailure = true), VendorWait.SpeechToTextFinal)
    }

    @Test
    fun aModelThatFailsGetsAnApology() = runTest {
        assertApologisesAndKeepsListening(Breaks(model = true), VendorWait.ModelFirstToken)
    }

    @Test
    fun aModelThatFailsInTheMiddleOfItsFirstSentenceGetsAnApologyAndNoneOfItIsSpoken() = runTest {
        val call = BrokenCall(this, Breaks(modelMidSentence = true))
        call.coordinator.call()
        assertEquals(emptyList(), call.voice.spoken.filter { it.startsWith("Your car has") })
        assertEquals(1, call.apologies())
    }

    @Test
    fun aModelThatKeepsCallingToolsGetsAnApologyAndTheCallGoesOn() = runTest {
        assertApologisesAndKeepsListening(Breaks(modelKeepsCallingTools = true), VendorWait.ModelFirstToken)
    }

    @Test
    fun textToSpeechThatFailsGetsAnApology() = runTest {
        assertApologisesAndKeepsListening(Breaks(textToSpeech = true), VendorWait.TextToSpeechFirstAudio)
    }

    @Test
    fun theWordsShownWhileTheUserTalkedAreAnsweredWhenSpeechToTextFails() = runTest {
        val call = BrokenCall(this, Breaks(speechToText = true))
        launch {
            delay(4_200)
            call.heard.heardSoFar.emit("Any codes")
        }
        call.coordinator.call()
        assertEquals(listOf("Any codes"), call.coordinator.transcript.value.filter { it.who == TranscriptLine.Who.User }.map { it.text })
        assertEquals(listOf<ModelMessage>(ModelMessage.UserSaid("Any codes")), call.model.asked.single().conversation.filterIsInstance<ModelMessage.UserSaid>())
        assertEquals(0, call.apologies())
        assertEquals(listOf(TurnMark.FinalFromInterim("Any codes".length, WordsMissing.Failed)), call.marks.all<TurnMark.FinalFromInterim>())
    }

    @Test
    fun aTurnWithNoInterimWordsWhoseSpeechToTextFailsEndsQuietly() = runTest {
        val call = BrokenCall(this, Breaks(speechToText = true))
        call.coordinator.call()
        assertEquals(emptyList(), call.model.asked)
        assertEquals(0, call.apologies())
        assertEquals(listOf(TurnMark.TurnDropped(VendorWait.SpeechToTextFinal, WordsMissing.Failed)), call.marks.all<TurnMark.TurnDropped>())
        assertEquals(emptyList(), call.coordinator.transcript.value.filter { it.who == TranscriptLine.Who.User })
    }

    @Test
    fun aTurnWhoseWordsAWarmUpRetryLostGetsOnlyTheWarmUpApologyAndNoModelCall() = runTest {
        val call = BrokenCall(this, Breaks(firstWarmUp = true, retryLosesTheWords = true))
        call.coordinator.call()
        assertEquals(emptyList(), call.model.asked)
        assertEquals(1, call.apologies())
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    @Test
    fun aWarmUpRetryThatFailsStillEndsTheSpeechToTextTurn() = runTest {
        val call = BrokenCall(this, Breaks(warmUp = true))
        call.coordinator.call()
        assertEquals(1, call.turnsEnded)
        assertEquals(emptyList(), call.model.asked)
    }

    @Test
    fun aTurnWithNoWordsIsNeverSentToTheModel() = runTest {
        val call = BrokenCall(this, Breaks(heardText = " "))
        call.coordinator.call()
        assertEquals(emptyList(), call.model.asked)
        assertEquals(0, call.apologies())
        assertEquals(listOf(TurnMark.HeardNoWords(200.milliseconds)), call.marks.all<TurnMark.HeardNoWords>())
        assertEquals(emptyList(), call.marks.all<TurnMark.VendorFailed>())
        assertEquals(emptyList(), call.coordinator.transcript.value.filter { it.who == TranscriptLine.Who.User })
    }

    @Test
    fun aFailedVendorIsLoggedWithWhatWentWrong() = runTest {
        val call = BrokenCall(this, Breaks(model = true))
        call.coordinator.call()
        assertEquals("Refused: server_error_unavailable", call.marks.all<TurnMark.VendorFailed>().single().cause)
    }

    @Test
    fun aSpeakerThatFailsStillDropsTheCall() = runTest {
        val call = BrokenCall(this, Breaks(speaker = true))
        assertFailsWith<IllegalStateException> { call.coordinator.call() }
        assertEquals(CallState.Dropped, call.coordinator.state.value)
    }

    private fun TestScope.emptyRounds(vararg rounds: List<ModelEvent>): BrokenCall = BrokenCall(this, Breaks(modelRounds = rounds.toList()))

    @Test
    fun anEmptyFirstRoundGetsAnApologyAndIsLogged() = runTest {
        val call = emptyRounds(emptyList())
        call.coordinator.call()
        assertEquals(1, call.apologies())
        assertEquals(listOf(TurnMark.ModelRoundEmpty(1, ModelFinish.Unstated)), call.marks.all<TurnMark.ModelRoundEmpty>())
    }

    @Test
    fun aRoundOfOnlySpacesGetsAnApologyAndIsLogged() = runTest {
        val call = emptyRounds(listOf(ModelEvent.Text("  "), ModelEvent.Text("\n"), ModelEvent.Finished(ModelFinish.Stop)))
        call.coordinator.call()
        assertEquals(1, call.apologies())
        assertEquals(listOf(TurnMark.ModelRoundEmpty(1, ModelFinish.Stop)), call.marks.all<TurnMark.ModelRoundEmpty>())
    }

    @Test
    fun anEmptyRoundAfterAToolCallGetsAnApologyAndIsLogged() = runTest {
        val call = emptyRounds(listOf(readFrame), emptyList())
        call.coordinator.call()
        assertEquals(1, call.apologies())
        assertEquals(listOf(TurnMark.ModelRoundEmpty(2, ModelFinish.Unstated)), call.marks.all<TurnMark.ModelRoundEmpty>())
    }

    @Test
    fun anEmptyRoundAfterOttoAnsweredEndsTheTurnQuietlyAndIsLogged() = runTest {
        val call = emptyRounds(listOf(ModelEvent.Text("Your car looks fine."), readFrame), emptyList())
        call.coordinator.call()
        assertEquals(0, call.apologies())
        assertEquals(listOf(TurnMark.ModelRoundEmpty(2, ModelFinish.Unstated)), call.marks.all<TurnMark.ModelRoundEmpty>())
        assertEquals("Your car looks fine.", call.coordinator.transcript.value.last { it.who == TranscriptLine.Who.Otto }.text.trim())
    }

    @Test
    fun aRoundCutOffByTheTokenLimitLogsThatReason() = runTest {
        val call = emptyRounds(listOf(ModelEvent.Finished(ModelFinish.MaxTokens)))
        call.coordinator.call()
        assertEquals(1, call.apologies())
        assertEquals(listOf(TurnMark.ModelRoundEmpty(1, ModelFinish.MaxTokens)), call.marks.all<TurnMark.ModelRoundEmpty>())
        assertEquals(emptyList(), call.marks.all<TurnMark.ModelFirstToken>())
    }

    @Test
    fun aRoundWithWordsIsSpokenWithNoApology() = runTest {
        val call = emptyRounds(listOf(ModelEvent.Text("Your car looks fine."), ModelEvent.Finished(ModelFinish.Stop)))
        call.coordinator.call()
        assertEquals(0, call.apologies())
        assertEquals(emptyList(), call.marks.all<TurnMark.ModelRoundEmpty>())
        assertEquals(TranscriptLine(TranscriptLine.Who.Otto, "Your car looks fine."), call.coordinator.transcript.value.untimed().last())
    }

    private companion object {
        const val AFTER_THE_TURN_MS = 20_000L
        val readFrame = ModelEvent.ToolCall("read_freeze_frame", emptyMap())
    }
}
