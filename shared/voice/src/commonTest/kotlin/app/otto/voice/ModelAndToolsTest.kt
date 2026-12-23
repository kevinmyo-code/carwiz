package app.otto.voice

import app.otto.model.CarDetails
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ModelAndToolsTest {
    private val marks = RecordedMarks()
    private val clearCodes = ModelEvent.ToolCall("reset_light", emptyMap())
    private val readCodes = ModelEvent.ToolCall("read_codes", emptyMap())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools = FakeCarTools()) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    @Test
    fun aTurnWithNoToolIsOneModelRoundStreamedAsItComes() = runTest {
        val model = model(listOf(ModelEvent.Text("Your car looks fine. "), ModelEvent.Text("No codes.")))
        assertEquals(listOf("Your car looks fine. ", "No codes."), answerer(model).answer(ModelMessage.UserSaid("How's my car?")).words())
        assertEquals(listOf(TurnMark.ModelFirstToken(1, 350.milliseconds)), marks.all<TurnMark.ModelFirstToken>())
    }

    @Test
    fun eachRoundTellsTheModelWhetherAnAdapterIsConnectedNow() = runTest {
        val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())
        val model = model(listOf(connect), listOf(ModelEvent.Text("You're connected.")))
        val obdLink = AdapterSeen.ConnectedNow("OBDLink CX")
        val tools = FakeCarTools(mapOf("connect_adapter" to "connected"), adapter = AdapterSeen.Never, adapterAfter = mapOf("connect_adapter" to obdLink))
        answerer(model, tools).answer(ModelMessage.UserSaid("It's plugged in.")).words()
        assertEquals(
            listOf("- OBD adapter: none has ever connected to this phone.", "- OBD adapter: OBDLink CX is connected now."),
            model.asked.map { request -> request.facts.lines().single { it.startsWith("- OBD adapter:") } },
        )
    }

    @Test
    fun eachRoundOffersTheToolsForTheAdapterStateAndKeepsTheToolAlreadyCalled() = runTest {
        val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())
        val model = model(listOf(connect), listOf(ModelEvent.Text("You're connected.")))
        val tools = FakeCarTools(mapOf("connect_adapter" to "connected"), adapter = AdapterSeen.Never, adapterAfter = mapOf("connect_adapter" to obdLinkConnected))
        answerer(model, tools).answer(ModelMessage.UserSaid("It's plugged in.")).words()
        val setupTools = listOf(OttoTool.ConnectAdapter, OttoTool.FindObdPort)
        assertEquals(listOf(setupTools, listOf(OttoTool.ConnectAdapter)), model.asked.map { request -> request.tools.filter { it in setupTools } })
    }

    @Test
    fun aToolCallRunsTheToolAndSendsItsResultInASecondRound() = runTest {
        val model = model(
            listOf(ModelEvent.Text("Clearing them."), clearCodes),
            listOf(ModelEvent.Text("Done, the light is off.")),
        )
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"))
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf("Clearing them.", "\n", "Done, the light is off."), said)
        assertEquals(listOf(clearCodes), tools.ran)
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.OttoSaid("Clearing them."),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("reset_light", "cleared"),
            ),
            model.asked.last().conversation,
        )
        assertEquals(listOf(1, 2), marks.all<TurnMark.ModelFirstToken>().map { it.round })
        assertEquals(listOf(TurnMark.ToolTime("reset_light", 12.milliseconds)), marks.all<TurnMark.ToolTime>())
    }

    @Test
    fun aToolStillRunningAfterAMomentGetsAShortCheckingLineSoTheTurnIsNotSilent() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done, the light is off.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"), takesMs = 3_000)
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf(FIRST_CHECK_IN, "\n", "Done, the light is off."), said)
        assertTrue(model.asked.last().conversation.none { it == ModelMessage.OttoSaid(FIRST_CHECK_IN) })
    }

    @Test
    fun theCheckingLineIsNeverTheSameTwiceInARowAndUsesEveryWording() = runTest {
        val turns = 12
        val model = model(*Array(turns * 2) { if (it % 2 == 0) listOf(clearCodes) else listOf(ModelEvent.Text("Done.")) })
        val answerer = answerer(model, FakeCarTools(mapOf("reset_light" to "cleared"), takesMs = 3_000))
        val lines = List(turns) { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).words().first() }
        assertEquals(emptyList(), lines.zipWithNext().filter { (before, after) -> before == after })
        assertEquals(setOf("Hang on, let me look.", "One sec, let me check.", "Let me take a look."), lines.toSet())
    }

    @Test
    fun aToolThatAnswersAtOnceGetsNoCheckingLine() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Done.")))
        val said = answerer(model, FakeCarTools(mapOf("reset_light" to "cleared"), takesMs = 50)).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf("Done."), said)
    }

    @Test
    fun ottoWhoAlreadySaidSomethingThisRoundGetsNoCheckingLine() = runTest {
        val model = model(listOf(ModelEvent.Text("Let me look."), clearCodes), listOf(ModelEvent.Text("Done.")))
        val said = answerer(model, FakeCarTools(mapOf("reset_light" to "cleared"), takesMs = 3_000)).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf("Let me look.", "\n", "Done."), said)
    }

    @Test
    fun wordsBeforeTwoToolCallsGetOneLineBreak() = runTest {
        val model = model(listOf(ModelEvent.Text("Let me look."), readCodes, clearCodes), listOf(ModelEvent.Text("Cleared P0420.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "reset_light" to "cleared"))
        assertEquals(listOf("Let me look.", "\n", "Cleared P0420."), answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words())
    }

    @Test
    fun aRoundWithTwoToolCallsSendsBothCallsAndThenBothAnswers() = runTest {
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Cleared P0420.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "reset_light" to "cleared"))
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf(readCodes, clearCodes), tools.ran)
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(readCodes),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("read_codes", "P0420"),
                ModelMessage.ToolAnswered("reset_light", "cleared"),
            ),
            model.asked.last().conversation,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun twoToolCallsInOneRoundWaitSideBySideAndAnswerInTheirOrder() = runTest {
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Cleared P0420.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "reset_light" to "cleared"), takesMsFor = mapOf("read_codes" to 4_000L, "reset_light" to 3_000L))
        answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertTrue(testScheduler.currentTime < 6_000, "the turn took ${testScheduler.currentTime} ms")
        assertEquals(
            listOf(ModelMessage.ToolAnswered("read_codes", "P0420"), ModelMessage.ToolAnswered("reset_light", "cleared")),
            model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>(),
        )
    }

    @Test
    fun theCheckingLineIsSaidOnceATurnEvenWhenASecondRoundWaitsToo() = runTest {
        val model = model(listOf(clearCodes), listOf(readCodes), listOf(ModelEvent.Text("Done.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "reset_light" to "cleared"), takesMs = 3_000)
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf(FIRST_CHECK_IN, "\n", "Done."), said)
    }

    @Test
    fun aRoundCutOffBetweenItsTwoToolsKeepsTheFirstAnswerAndAnswersTheSecond() = runTest {
        val model = model(listOf(readCodes, clearCodes), listOf(ModelEvent.Text("Hi.")))
        val tools = FakeCarTools(mapOf("read_codes" to "P0420", "reset_light" to "cleared"), takesMsFor = mapOf("read_codes" to 5_000L, "reset_light" to 9_000L))
        val answerer = answerer(model, tools)
        val answering = launch { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).words() }
        delay(7_000)
        answering.cancel()
        answerer.answer(ModelMessage.UserSaid("Hello")).words()
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(readCodes),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("read_codes", "P0420"),
                ModelMessage.ToolAnswered("reset_light", OttoBrief.TOOL_GAVE_NO_ANSWER),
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
        ModelAndTools(model, FakeCarTools(mapOf("reset_light" to "cleared")), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf(TurnMark.ModelRequest(440.milliseconds)), marks.all<TurnMark.ModelRequest>())
    }

    @Test
    fun aToolThatTimesOutIsStillAnsweredInTheConversation() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Hi.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"), takesMs = 60_000)
        val answerer = answerer(model, tools)
        assertFailsWith<VendorTimeout> { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).words() }
        answerer.answer(ModelMessage.UserSaid("Hello")).words()
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("reset_light", OttoBrief.TOOL_GAVE_NO_ANSWER),
                ModelMessage.UserSaid("Hello"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aToolCutOffByABargeInIsStillAnsweredInTheConversation() = runTest {
        val model = model(listOf(clearCodes), listOf(ModelEvent.Text("Hi.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"), takesMs = 5_000)
        val answerer = answerer(model, tools)
        val answering = launch { answerer.answer(ModelMessage.UserSaid("Clear my codes.")).words() }
        delay(1_000)
        answering.cancel()
        answerer.answer(ModelMessage.UserSaid("Hello")).words()
        assertEquals(
            listOf(
                ModelMessage.UserSaid("Clear my codes."),
                ModelMessage.ToolCalled(clearCodes),
                ModelMessage.ToolAnswered("reset_light", OttoBrief.TOOL_GAVE_NO_ANSWER),
                ModelMessage.UserSaid("Hello"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun theSelectedCarIsInTheFirstRequestWithNoToolRunToFetchIt() = runTest {
        val model = model(listOf(ModelEvent.Text("One code, P0420.")))
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        answerer(model, tools).answer(ModelMessage.UserSaid("How is my car doing?")).words()
        assertEquals(gtiWithACatalystCode, model.asked.single().car)
        assertEquals(emptyList(), tools.ran)
    }

    @Test
    fun aPhotoTurnReachesTheModelInTheSameRequestAsTheCarFactsWithNoToolRun() = runTest {
        val model = model(listOf(ModelEvent.Text("That is coolant on the hose.")))
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        answerer(model, tools).answer(ModelMessage.UserShowed(aCoolantLeak)).words()
        val asked = model.asked.single()
        assertEquals(gtiWithACatalystCode, asked.car)
        assertEquals(listOf(ModelMessage.UserShowed(aCoolantLeak)), asked.conversation)
        assertEquals(emptyList(), tools.ran)
    }

    @Test
    fun aPhotosBytesGoOnlyWithItsOwnTurnAndLaterTurnsCarryAMarker() = runTest {
        val model = model(listOf(ModelEvent.Text("Coolant on the hose.")))
        val answerer = answerer(model)
        answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).words()
        answerer.answer(ModelMessage.UserSaid("Is it bad?")).words()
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
    fun aPhotoTurnCutOffBeforeOttoAnsweredSendsThePhotoWithTheNextTurn() = runTest {
        val model = model(listOf(ModelEvent.Text("Hi.")))
        val answerer = answerer(model)
        val showing = launch { answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).words() }
        delay(100)
        showing.cancel()
        answerer.answer(ModelMessage.UserSaid("You see it?")).words()
        assertEquals(listOf(ModelMessage.UserShowed(aCoolantLeak), ModelMessage.UserSaid("You see it?")), model.asked.last().conversation)
    }

    @Test
    fun anUnansweredPhotoBecomesAMarkerOnceTheTurnAfterItIsAnswered() = runTest {
        val model = model(listOf(ModelEvent.Text("Coolant on the hose.")))
        val answerer = answerer(model)
        val showing = launch { answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).words() }
        delay(100)
        showing.cancel()
        answerer.answer(ModelMessage.UserSaid("You see it?")).words()
        answerer.answer(ModelMessage.UserSaid("Is it bad?")).words()
        assertEquals(
            listOf(
                ModelMessage.UserSaid(OttoBrief.PHOTO_SHOWN_EARLIER),
                ModelMessage.UserSaid("You see it?"),
                ModelMessage.OttoSaid("Coolant on the hose."),
                ModelMessage.UserSaid("Is it bad?"),
            ),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aPhotoTurnCutOffAfterOttoBeganSpeakingKeepsItsMarker() = runTest {
        val clock = TestClock(testScheduler.timeSource)
        val model = FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text("That is coolant. "), ModelEvent.Text("It is leaking."))), nextTokenMs = 500)
        val answerer = answerer(model)
        val showing = launch { answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).words() }
        delay(400)
        showing.cancel()
        answerer.answer(ModelMessage.UserSaid("Is it bad?")).words()
        assertEquals(
            listOf(ModelMessage.UserSaid(OttoBrief.PHOTO_SHOWN_EARLIER), ModelMessage.OttoSaid("That is coolant. "), ModelMessage.UserSaid("Is it bad?")),
            model.asked.last().conversation,
        )
    }

    @Test
    fun theRequestCarriesOnePhotosBytesHoweverManyPhotosTheCallHas() = runTest {
        val model = model(listOf(ModelEvent.Text("I see it.")))
        val answerer = answerer(model)
        repeat(20) { answerer.answer(ModelMessage.UserShowed(Photo(ByteArray(Photo.MAX_BYTES), PhotoType.Jpeg))).words() }
        val photoBytes = model.asked.map { asked -> asked.conversation.filterIsInstance<ModelMessage.UserShowed>().sumOf { it.photo.bytes.size } }
        assertEquals(List(20) { Photo.MAX_BYTES }, photoBytes)
    }

    @Test
    fun aSecondPhotoSentBeforeOttoAnsweredTheFirstCarriesOnlyItsOwnBytes() = runTest {
        val model = model(listOf(ModelEvent.Text("I see it.")))
        val answerer = answerer(model)
        val showing = launch { answerer.answer(ModelMessage.UserShowed(aCoolantLeak)).words() }
        delay(100)
        showing.cancel()
        val second = Photo(ByteArray(8), PhotoType.Jpeg)
        answerer.answer(ModelMessage.UserShowed(second)).words()
        assertEquals(listOf(ModelMessage.UserSaid(OttoBrief.PHOTO_SHOWN_EARLIER), ModelMessage.UserShowed(second)), model.asked.last().conversation)
    }

    @Test
    fun aNewScanReachesTheNextTurnWithoutWarmingTheFixedPromptAgain() = runTest {
        val model = model(listOf(ModelEvent.Text("Noted.")))
        val tools = FakeCarTools(snapshot = gtiWithACatalystCode)
        val answerer = answerer(model, tools)
        answerer.warmUp()
        answerer.answer(ModelMessage.UserSaid("How is my car doing?")).words()
        tools.snapshot = gtiClearAfterARepair
        answerer.answer(ModelMessage.UserSaid("And now?")).words()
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
        answerer(model, tools).answer(ModelMessage.UserSaid("It's a Volkswagen.")).words()
        assertEquals(listOf<CarSnapshot>(gtiNotSetUp, saved), model.asked.map { it.car })
    }

    @Test
    fun theLastRoundSendsTheToolsAnswersAndAsksForAnAnswerWithoutTools() = runTest {
        val model = model(listOf(clearCodes), listOf(clearCodes), listOf(ModelEvent.Text("Both cleared.")))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"))
        val said = answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words()
        assertEquals(listOf("Both cleared."), said)
        assertEquals(ModelAndTools.MAX_ROUNDS - 1, tools.ran.size)
        assertEquals(listOf(true, true, false), model.asked.map { it.toolsAllowed })
        assertEquals(ModelMessage.ToolAnswered("reset_light", "cleared"), model.asked.last().conversation.last())
    }

    @Test
    fun aModelThatCallsAToolWithNoWordsEvenWithNoneDeclaredFailsAsAVendorFailure() = runTest {
        val model = model(listOf(clearCodes))
        val tools = FakeCarTools(mapOf("reset_light" to "cleared"))
        val failure = assertFailsWith<VendorFailure> { answerer(model, tools).answer(ModelMessage.UserSaid("Clear my codes.")).words() }
        assertEquals(VendorWait.ModelNextToken, failure.wait)
        assertEquals(ModelAndTools.MAX_ROUNDS - 1, tools.ran.size)
        assertEquals(listOf(ToolUse.Allowed, ToolUse.Allowed, ToolUse.Withheld, ToolUse.Undeclared), model.asked.map { it.toolUse })
        assertEquals(VendorWait.ModelNextToken, marks.all<TurnMark.VendorFailed>().single().wait)
    }

    @Test
    fun theNextTurnCarriesTheConversationSoFar() = runTest {
        val model = model(listOf(ModelEvent.Text("Hi.")))
        val answerer = answerer(model)
        answerer.answer(ModelMessage.UserSaid("Hello")).words()
        answerer.answer(ModelMessage.UserSaid("And now?")).words()
        assertEquals(
            listOf(ModelMessage.UserSaid("Hello"), ModelMessage.OttoSaid("Hi."), ModelMessage.UserSaid("And now?")),
            model.asked.last().conversation,
        )
    }

    @Test
    fun aModelThatNeverAnswersTimesOutWithANamedErrorAndAMark() = runTest {
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(ModelEvent.Text("Too late."))), firstTokenMs = listOf(60_000))
        val timeout = assertFailsWith<VendorTimeout> { answerer(model).answer(ModelMessage.UserSaid("Clear my codes.")).words() }
        assertEquals(VendorWait.ModelFirstToken, timeout.wait)
        val waited = MODEL_FIRST_TOKEN_TIMEOUT_MS.milliseconds
        assertEquals(listOf(TurnMark.TimedOut(VendorWait.ModelFirstToken, waited)), marks.all<TurnMark.TimedOut>())
    }
}
