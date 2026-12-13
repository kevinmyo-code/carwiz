package app.otto.voice

import app.otto.model.CarDetails
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ModelAndToolsTest {
    private val marks = RecordedMarks()
    private val clearCodes = ModelEvent.ToolCall("clear_codes", emptyMap())
    private val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools = FakeCarTools()) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {})

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private val lowCoolant = listOf(ModelEvent.Text("Your coolant is low. "), ModelEvent.Text("Top it up soon."))
    private val okay = listOf(ModelEvent.Text("Okay."))

    @Test
    fun aReplyHeardOnlyToItsFirstSentenceKeepsOnlyThatSentenceInTheHistory() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(ModelMessage.UserSaid("How's my car?")).toList()
        otto.heard("Your coolant is low. ".length)
        otto.answer(ModelMessage.UserSaid("What else?")).toList()
        assertEquals(
            listOf(ModelMessage.UserSaid("How's my car?"), ModelMessage.OttoSaid("Your coolant is low. "), ModelMessage.UserSaid("What else?")),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aRoundCutWhileItStreamsKeepsTheWordsHeardSoFar() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(ModelMessage.UserSaid("How's my car?"))
            .onEach { if (it.startsWith("Top")) otto.heard("Your coolant is low. ".length) }
            .take(2)
            .toList()
        otto.answer(ModelMessage.UserSaid("What else?")).toList()
        assertEquals(ModelMessage.OttoSaid("Your coolant is low. "), model.asked.last().conversation[1])
    }

    @Test
    fun aReplyCutBeforeAnyWordWasHeardLeavesNoOttoLineInTheHistory() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(ModelMessage.UserSaid("How's my car?")).toList()
        otto.heard(0)
        otto.answer(ModelMessage.UserSaid("What else?")).toList()
        assertEquals(listOf(ModelMessage.UserSaid("How's my car?"), ModelMessage.UserSaid("What else?")), model.asked.last().conversation)
    }

    @Test
    fun wordsHeardLaterComeBackIntoTheHistory() = runTest {
        val model = model(lowCoolant, okay)
        val otto = answerer(model)
        otto.answer(ModelMessage.UserSaid("How's my car?")).toList()
        otto.heard(0)
        otto.heard("Your coolant is low. Top it up soon.".length)
        otto.answer(ModelMessage.UserSaid("What else?")).toList()
        assertEquals(ModelMessage.OttoSaid("Your coolant is low. Top it up soon."), model.asked.last().conversation[1])
    }

    @Test
    fun aToolRoundIsTrimmedAcrossItsCheckingLineAndLineBreaks() = runTest {
        val model = model(
            listOf(ModelEvent.Text("Clearing them."), clearCodes),
            listOf(ModelEvent.Text("Done. The light is off.")),
            okay,
        )
        val otto = answerer(model, FakeCarTools(mapOf("clear_codes" to "cleared")))
        otto.answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        otto.heard("Clearing them.\nDone. ".length)
        otto.answer(ModelMessage.UserSaid("Thanks.")).toList()
        assertEquals(
            listOf(ModelMessage.OttoSaid("Clearing them."), ModelMessage.OttoSaid("Done. ")),
            model.asked.last().conversation.filterIsInstance<ModelMessage.OttoSaid>(),
        )
    }

    @Test
    fun aTurnWithNoToolIsOneModelRoundStreamedAsItComes() = runTest {
        val model = model(listOf(ModelEvent.Text("Your car "), ModelEvent.Text("looks fine.")))
        assertEquals(listOf("Your car ", "looks fine."), answerer(model).answer(ModelMessage.UserSaid("How's my car?")).toList())
        assertEquals(listOf(TurnMark.ModelFirstToken(1, 350.milliseconds)), marks.all<TurnMark.ModelFirstToken>())
    }

    @Test
    fun eachRoundTellsTheModelWhetherAnAdapterIsConnectedNow() = runTest {
        val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())
        val model = model(listOf(connect), listOf(ModelEvent.Text("You're connected.")))
        val obdLink = AdapterSeen.ConnectedNow("OBDLink CX")
        val tools = FakeCarTools(mapOf("connect_adapter" to "connected"), adapter = AdapterSeen.Never, adapterAfter = mapOf("connect_adapter" to obdLink))
        answerer(model, tools).answer(ModelMessage.UserSaid("It's plugged in.")).toList()
        assertEquals(listOf(AdapterSeen.Never, obdLink), model.asked.map { it.adapter })
    }

    @Test
    fun aToolCallRunsTheToolAndSendsItsResultInASecondRound() = runTest {
        val model = model(
            listOf(ModelEvent.Text("Clearing them."), clearCodes),
            listOf(ModelEvent.Text("Done, the light is off.")),
        )
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"))
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf("Clearing them.", "\n", "Done, the light is off."), said)
        assertEquals(listOf(clearCodes), tools.ran)
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.OttoSaid("Clearing them."),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("clear_codes", "cleared"),
            ),
            model.asked.last().conversation,
        )
        assertEquals(listOf(1, 2), marks.all<TurnMark.ModelFirstToken>().map { it.round })
        assertEquals(listOf(TurnMark.ToolTime("clear_codes", 12.milliseconds)), marks.all<TurnMark.ToolTime>())
    }

    @Test
    fun aToolStillRunningAfterAMomentGetsAShortCheckingLineSoTheTurnIsNotSilent() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done, the light is off.")))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"), takesMs = 3_000)
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf(OttoBrief.CHECKING_THE_CAR, "\n", "Done, the light is off."), said)
        assertTrue(model.asked.last().conversation.none { it == ModelMessage.OttoSaid(OttoBrief.CHECKING_THE_CAR) })
    }

    @Test
    fun aToolThatAnswersAtOnceGetsNoCheckingLine() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val said = answerer(model, FakeCarTools(mapOf("clear_codes" to "cleared"), takesMs = 50)).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf("Done."), said)
    }

    @Test
    fun ottoWhoAlreadySaidSomethingThisRoundGetsNoCheckingLine() = runTest {
        val model = model(listOf(ModelEvent.Text("Let me look."), clearCodes), listOf(ModelEvent.Text("Done.")))
        val said = answerer(model, FakeCarTools(mapOf("clear_codes" to "cleared"), takesMs = 3_000)).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf("Let me look.", "\n", "Done."), said)
    }

    @Test
    fun aRoundWithTwoToolCallsSendsBothCallsAndThenBothAnswers() = runTest {
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Cleared P0420.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "clear_codes" to "cleared"))
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf(readCodes, clearCodes), tools.ran)
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(readCodes),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("read_codes", "P0420"),
                ModelMessage.ToolAnswered("clear_codes", "cleared"),
            ),
            model.asked.last().conversation,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun twoToolCallsInOneRoundWaitSideBySideAndAnswerInTheirOrder() = runTest {
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Cleared P0420.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "clear_codes" to "cleared"), takesMsFor = mapOf("read_codes" to 4_000L, "clear_codes" to 3_000L))
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertTrue(testScheduler.currentTime < 6_000, "the turn took ${testScheduler.currentTime} ms")
        assertEquals(
            listOf(ModelMessage.ToolAnswered("read_codes", "P0420"), ModelMessage.ToolAnswered("clear_codes", "cleared")),
            model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>(),
        )
    }

    @Test
    fun theCheckingLineIsSaidOnceATurnEvenWhenASecondRoundWaitsToo() = runTest {
        val model = model(listOf(clearCodes), listOf(readCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "clear_codes" to "cleared"), takesMs = 3_000)
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf(OttoBrief.CHECKING_THE_CAR, "\n", "Done."), said)
    }

    @Test
    fun aRoundCutOffBetweenItsTwoToolsKeepsTheFirstAnswerAndAnswersTheSecond() = runTest {
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Hi.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "clear_codes" to "cleared"), takesMsFor = mapOf("read_codes" to 5_000L, "clear_codes" to 9_000L))
        val answerer = answerer(model, tools)
        val answering = launch { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).toList() }
        delay(7_000)
        answering.cancel()
        answerer.answer(ModelMessage.UserSaid("Hello")).toList()
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(readCodes),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("read_codes", "P0420"),
                ModelMessage.ToolAnswered("clear_codes", OttoBrief.TOOL_GAVE_NO_ANSWER),
                ModelMessage.UserSaid("Hello"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun onlyTheFirstModelRequestAfterTheTurnEndIsTimedFromIt() = runTest {
        val timer = TurnTimer(testScheduler.timeSource, marks)
        val model = model(listOf(ModelEvent.Text("Clearing them."), clearCodes), listOf(ModelEvent.Text("Done.")))
        timer.turnEnded(TurnEndReason.Early, 300.milliseconds)
        delay(440)
        ModelAndTools(model, FakeCarTools(mapOf("clear_codes" to "cleared")), KnownIssues(FakeVehicleKnowledge()), timer, unusedConsultant, {}).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf(TurnMark.ModelRequest(440.milliseconds)), marks.all<TurnMark.ModelRequest>())
    }

    @Test
    fun aToolThatTimesOutIsStillAnsweredInTheConversation() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Hi.")))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"), takesMs = 60_000)
        val answerer = answerer(model, tools)
        assertFailsWith<VendorTimeout> { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).toList() }
        answerer.answer(ModelMessage.UserSaid("Hello")).toList()
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("clear_codes", OttoBrief.TOOL_GAVE_NO_ANSWER),
                ModelMessage.UserSaid("Hello"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aToolCutOffByABargeInIsStillAnsweredInTheConversation() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Hi.")))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"), takesMs = 5_000)
        val answerer = answerer(model, tools)
        val answering = launch { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).toList() }
        delay(1_000)
        answering.cancel()
        answerer.answer(ModelMessage.UserSaid("Hello")).toList()
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("clear_codes", OttoBrief.TOOL_GAVE_NO_ANSWER),
                ModelMessage.UserSaid("Hello"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun theSelectedCarIsInTheFirstRequestWithNoToolRunToFetchIt() = runTest {
        val model = model(listOf(ModelEvent.Text("One code, P0420.")))
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        answerer(model, tools).answer(ModelMessage.UserSaid("Any codes on my car?")).toList()
        assertEquals(gtiWithACatalystCode, model.asked.single().car)
        assertEquals(emptyList(), tools.ran)
    }

    @Test
    fun aPhotoTurnReachesTheModelInTheSameRequestAsTheCarFactsWithNoToolRun() = runTest {
        val model = model(listOf(ModelEvent.Text("That is coolant on the hose.")))
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        answerer(model, tools).answer(ModelMessage.UserShowed(aCoolantLeak)).toList()
        val asked = model.asked.single()
        assertEquals(gtiWithACatalystCode, asked.car)
        assertEquals(listOf(ModelMessage.UserShowed(aCoolantLeak)), asked.conversation)
        assertEquals(emptyList(), tools.ran)
    }

    @Test
    fun aPhotosBytesGoOnlyWithItsOwnTurnAndLaterTurnsCarryAMarker() = runTest {
        val model = model(listOf(ModelEvent.Text("Coolant on the hose.")))
        val answerer = answerer(model)
        answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList()
        answerer.answer(ModelMessage.UserSaid("Is it bad?")).toList()
        assertEquals(listOf(ModelMessage.UserShowed(aCoolantLeak)), model.asked.first().conversation)
        assertEquals(
            listOf(
                ModelMessage.UserSaid(OttoBrief.PHOTO_SHOWN_EARLIER),
                ModelMessage.OttoSaid("Coolant on the hose."),
                ModelMessage.UserSaid("Is it bad?"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aPhotoTurnCutOffBeforeOttoAnsweredLeavesNoMarker() = runTest {
        val model = model(listOf(ModelEvent.Text("Hi.")))
        val answerer = answerer(model)
        val showing = launch { answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList() }
        delay(100)
        showing.cancel()
        answerer.answer(ModelMessage.UserSaid("Hello")).toList()
        assertEquals(listOf<ModelMessage>(ModelMessage.UserSaid("Hello")), model.asked.last().conversation)
    }

    @Test
    fun aPhotoTurnCutOffAfterOttoBeganSpeakingKeepsItsMarker() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text("That is "), ModelEvent.Text("coolant."))), nextTokenMs = 500)
        val answerer = answerer(model)
        val showing = launch { answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).toList() }
        delay(400)
        showing.cancel()
        answerer.answer(ModelMessage.UserSaid("Is it bad?")).toList()
        assertEquals(
            listOf<ModelMessage>(ModelMessage.UserSaid(OttoBrief.PHOTO_SHOWN_EARLIER), ModelMessage.UserSaid("Is it bad?")),
            model.asked.last().conversation,
        )
    }

    @Test
    fun theRequestCarriesOnePhotosBytesHoweverManyPhotosTheCallHas() = runTest {
        val model = model(listOf(ModelEvent.Text("I see it.")))
        val answerer = answerer(model)
        repeat(20) { answerer.answer(ModelMessage.UserShowed(Photo(ByteArray(Photo.MAX_BYTES), PhotoType.Jpeg))).toList() }
        val photoBytes = model.asked.map { asked -> asked.conversation.filterIsInstance<ModelMessage.UserShowed>().sumOf { it.photo.bytes.size } }
        assertEquals(List(20) { Photo.MAX_BYTES }, photoBytes)
    }

    @Test
    fun aNewScanReachesTheNextTurnWithoutWarmingTheFixedPromptAgain() = runTest {
        val model = model(listOf(ModelEvent.Text("Noted.")))
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        val answerer = answerer(model, tools)
        answerer.warmUp(FakeMemory().recall())
        answerer.answer(ModelMessage.UserSaid("Any codes?")).toList()
        tools.snapshot = gtiClearAfterARepair
        answerer.answer(ModelMessage.UserSaid("And now?")).toList()
        assertEquals(listOf<CarSnapshot>(gtiWithACatalystCode, gtiClearAfterARepair), model.asked.map { it.car })
        assertEquals(1, model.warmUps)
        assertEquals(emptyList(), tools.ran)
    }

    @Test
    fun theRoundAfterASaveSeesTheSavedDetails() = runTest {
        val save = ModelEvent.ToolCall("save_car_details", mapOf("make" to "Volkswagen"))
        val model = model(listOf(save), listOf(ModelEvent.Text("Got it.")))
        val saved = gtiNotSetUp.copy(setup = gtiNotSetUp.setup.copy(details = CarDetails("Volkswagen", null, null, null, null)))
        val tools = FakeCarTools(mapOf("save_car_details" to "Saved make Volkswagen."), snapshot = gtiNotSetUp, carAfter = mapOf("save_car_details" to saved))
        answerer(model, tools).answer(ModelMessage.UserSaid("It's a Volkswagen.")).toList()
        assertEquals(listOf<CarSnapshot>(gtiNotSetUp, saved), model.asked.map { it.car })
    }

    @Test
    fun theLastRoundSendsTheToolsAnswersAndAsksForAnAnswerWithoutTools() = runTest {
        val model = model(listOf(clearCodes), listOf(clearCodes), listOf(ModelEvent.Text("Both cleared.")))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"))
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList()
        assertEquals(listOf("Both cleared."), said)
        assertEquals(ModelAndTools.MAX_ROUNDS - 1, tools.ran.size)
        assertEquals(listOf(true, true, false), model.asked.map { it.toolsAllowed })
        assertEquals(ModelMessage.ToolAnswered("clear_codes", "cleared"), model.asked.last().conversation.last())
    }

    @Test
    fun aModelThatCallsAToolWhenToldToAnswerWithoutFailsAsAVendorFailure() = runTest {
        val model = model(listOf(ModelEvent.Text("Checking."), clearCodes))
        val tools = FakeCarTools(mapOf("clear_codes" to "cleared"))
        val failure = assertFailsWith<VendorFailure> { answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).toList() }
        assertEquals(VendorWait.ModelNextToken, failure.wait)
        assertEquals(ModelAndTools.MAX_ROUNDS - 1, tools.ran.size)
        assertEquals(VendorWait.ModelNextToken, marks.all<TurnMark.VendorFailed>().single().wait)
    }

    @Test
    fun theNextTurnCarriesTheConversationSoFar() = runTest {
        val model = model(listOf(ModelEvent.Text("Hi.")))
        val answerer = answerer(model)
        answerer.answer(ModelMessage.UserSaid("Hello")).toList()
        answerer.answer(ModelMessage.UserSaid("And now?")).toList()
        assertEquals(
            listOf(ModelMessage.UserSaid("Hello"), ModelMessage.OttoSaid("Hi."), ModelMessage.UserSaid("And now?")),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aModelThatNeverAnswersTimesOutWithANamedErrorAndAMark() = runTest {
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(ModelEvent.Text("Too late."))), firstTokenMs = listOf(60_000))
        val timeout = assertFailsWith<VendorTimeout> { answerer(model).answer(ModelMessage.UserSaid("Clear my codes.")).toList() }
        assertEquals(VendorWait.ModelFirstToken, timeout.wait)
        val waited = MODEL_FIRST_TOKEN_TIMEOUT_MS.milliseconds
        assertEquals(listOf(TurnMark.TimedOut(VendorWait.ModelFirstToken, waited)), marks.all<TurnMark.TimedOut>())
    }
}
