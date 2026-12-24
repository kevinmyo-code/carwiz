package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class LookUpsAheadTest {
    private val marks = RecordedMarks()
    private val cards = CallCards()
    private val whatsWrong = ModelMessage.UserSaid("What's wrong with my car?")
    private val reply = listOf(ModelEvent.Text("Your catalyst is wearing out."))
    private val steadyTest = GuidedTest("catalyst", listOf(TestStep.Steady(1500, 3000, 20)), TestRun.StepsLeft(emptyList()))

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.otto(model: LanguageModel, car: CarSnapshot, playbooks: CodePlaybooks = FakeCodePlaybooks()) =
        otto(model, LiveCarTools(FakeCarReadings(), car, playbooks))

    private fun TestScope.otto(model: LanguageModel, tools: CarTools) = ModelAndTools(
        model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, marks),
        unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }, cards = cards,
    )

    private fun lookUp(code: String) = ModelEvent.ToolCall("code_playbook", mapOf("code" to code))

    private fun told(code: String, meaning: String = "Meaning not known") =
        "No checked playbook for $code, $meaning. Answer from general knowledge, and say it is general advice, not a checked playbook."

    private fun lookedUp(vararg codes: String): List<ModelMessage> =
        codes.map { ModelMessage.ToolCalled(lookUp(it)) } + codes.map { ModelMessage.ToolAnswered("code_playbook", told(it)) }

    private val recalls = ModelEvent.ToolCall("look_up_known_issues", emptyMap())
    private val monitorTests = ModelEvent.ToolCall("read_monitor_tests", emptyMap())
    private val recallsAndMisfires = ModelMessage.UserSaid("Any recalls on this car, and which cylinder is misfiring?")
    private val bothAnswers = mapOf(recalls.name to "One open recall.", monitorTests.name to "Cylinder 2 misfired 40 times.")

    private fun gti(answers: Map<String, String>, takesMsFor: Map<String, Long> = emptyMap()) =
        FakeCarTools(answers, gtiWithACatalystCode, obdLinkConnected, takesMsFor = takesMsFor)

    private fun answered(call: ModelEvent.ToolCall): List<ModelMessage> =
        listOf(ModelMessage.ToolCalled(call), ModelMessage.ToolAnswered(call.name, bothAnswers.getValue(call.name)))

    private fun FakeLanguageModel.firstAsked() = asked.first().conversation

    private fun codes(vararg codes: String) = gtiWithACatalystCode.copy(codes = codes.map { CarCode(it, "Meaning not known") })

    @Test
    fun aQuestionAboutTheCarsCodeIsAnsweredInOneModelRoundWithThePlaybookAlreadyInIt() = runTest {
        val model = model(reply)
        val said = otto(model, gtiWithACatalystCode).answer(whatsWrong).map { it.words to currentTime }.toList()
        assertEquals(listOf("Your catalyst is wearing out." to 350L), said)
        assertEquals(listOf(whatsWrong) + lookedUp("P0420"), model.asked.single().conversation)
    }

    @Test
    fun aGuessAlreadyCarriesThePlaybookSoItIsKeptAndEachCodeIsLookedUpOnce() = runTest {
        val model = model(reply)
        val playbooks = FakeCodePlaybooks()
        val otto = otto(model, gtiWithACatalystCode, playbooks)
        val guess = otto.speculate(this, ModelMessage.UserSaid("what's wrong with my car"))
        delay(200)
        val saidAtMs = otto.answer(whatsWrong, guess).map { currentTime }.toList()
        assertEquals(listOf(350L), saidAtMs)
        assertEquals(1, model.asked.size)
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
        assertEquals(listOf("P0420"), playbooks.asked)
    }

    @Test
    fun aLiveResultThatMovesOnAfterTheGuessDoesNotCostTheGuess() = runTest {
        var reads = 0
        val moving = FakeCodePlaybooks { PlaybookLookup.NoPlaybook(CarCode(it, "read ${++reads}")) }
        val model = model(reply)
        val otto = otto(model, gtiWithACatalystCode, moving)
        val guess = otto.speculate(this, whatsWrong)
        delay(200)
        otto.answer(whatsWrong, guess).toList()
        otto.answer(ModelMessage.UserSaid("Thanks.")).toList()
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
        val remembered = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>()
        assertEquals(listOf(told("P0420", "read 1")), remembered.map { it.result })
    }

    @Test
    fun aGuessWhoseWordsChangedIsAskedAgainWithThePlaybook() = runTest {
        val model = model(reply)
        val otto = otto(model, gtiWithACatalystCode)
        val guess = otto.speculate(this, ModelMessage.UserSaid("what's wrong with"))
        delay(200)
        assertEquals(listOf("Your catalyst is wearing out."), otto.answer(whatsWrong, guess).words())
        assertEquals(listOf(TurnMark.SpeculationDiscarded(SpeculationLoss.Changed)), marks.all<TurnMark.SpeculationDiscarded>())
        assertEquals(listOf(whatsWrong) + lookedUp("P0420"), model.asked.last().conversation)
    }

    @Test
    fun onlyATurnThatIsAnsweredShowsTheTestCardAndLogsTheLookUp() = runTest {
        val playbook = PlaybookFacts("P0420", "Catalyst", emptyList(), listOf("a worn catalyst"), "Replace it.", 500, 2_500, steadyTest)
        val otto = otto(model(reply), gtiWithACatalystCode, FakeCodePlaybooks { PlaybookLookup.Found(playbook) })
        val dropped = otto.speculate(this, whatsWrong)
        delay(200)
        dropped.discard(SpeculationLoss.KeptTalking)
        assertEquals(emptyList(), cards.deck.value.cards)
        assertEquals(emptyList(), marks.all<TurnMark.ToolArgs>())
        otto.answer(whatsWrong).toList()
        assertEquals(listOf<CallCard>(CallCard.GuidedTest("P0420", steadyTest)), cards.deck.value.cards)
        assertEquals(listOf(TurnMark.ToolArgs("code_playbook", mapOf("code" to "P0420"))), marks.all<TurnMark.ToolArgs>())
        assertEquals(listOf("code_playbook"), marks.all<TurnMark.ToolTime>().map { it.tool })
        assertEquals(listOf("code_playbook"), marks.all<TurnMark.ToolAnswered>().map { it.tool })
    }

    @Test
    fun everyCodeOnTheCarIsLookedUpUpToThree() = runTest {
        val three = model(reply)
        otto(three, codes("P0301", "P0171", "P0420")).answer(whatsWrong).toList()
        assertEquals(listOf(whatsWrong) + lookedUp("P0301", "P0171", "P0420"), three.firstAsked())
        val four = model(reply)
        otto(four, codes("P0301", "P0171", "P0420", "P0128")).answer(whatsWrong).toList()
        assertEquals(listOf<ModelMessage>(whatsWrong), four.firstAsked())
    }

    @Test
    fun aCodeStoredTwiceIsLookedUpOnce() = runTest {
        val model = model(reply)
        otto(model, gtiWithTheSameCodeTwice).answer(whatsWrong).toList()
        assertEquals(listOf(whatsWrong) + lookedUp("P0420"), model.firstAsked())
    }

    @Test
    fun aCodeTheUserNamesIsTheOnlyOneLookedUp() = runTest {
        val model = model(reply)
        val named = ModelMessage.UserSaid("What does the code P zero one seven one mean?")
        otto(model, codes("P0301", "P0171")).answer(named).toList()
        assertEquals(listOf(named) + lookedUp("P0171"), model.firstAsked())
    }

    @Test
    fun aCodeTheCarDoesNotHaveIsLeftToTheModel() = runTest {
        val model = model(reply)
        val other = ModelMessage.UserSaid("What does the code P0500 mean?")
        otto(model, gtiWithACatalystCode).answer(other).toList()
        assertEquals(listOf<ModelMessage>(other), model.firstAsked())
    }

    @Test
    fun aLookUpThatWaitsForTheCarIsLeftToTheModelWhichCallsItAsBefore() = runTest {
        val model = model(listOf(lookUp("P0420")), reply)
        val slow = FakeCodePlaybooks(takesMs = 150)
        val said = otto(model, gtiWithACatalystCode, slow).answer(whatsWrong).words()
        assertEquals(listOf("Your catalyst is wearing out."), said)
        assertEquals(listOf(listOf(whatsWrong), listOf(whatsWrong) + lookedUp("P0420")), model.asked.map { it.conversation })
        assertEquals(emptyList(), marks.all<TurnMark.VendorFailed>())
    }

    @Test
    fun aLookUpThatFailsIsLeftToTheModelWhichCallsItAsBefore() = runTest {
        var asked = 0
        val locked = FakeCodePlaybooks { if (++asked == 1) throw IllegalStateException("database is locked") else PlaybookLookup.NoPlaybook(CarCode(it, "Meaning not known")) }
        val model = model(listOf(lookUp("P0420")), reply)
        val said = otto(model, gtiWithACatalystCode, locked).answer(whatsWrong).words()
        assertEquals(listOf("Your catalyst is wearing out."), said)
        assertEquals(listOf(listOf(whatsWrong), listOf(whatsWrong) + lookedUp("P0420")), model.asked.map { it.conversation })
        assertEquals(listOf(VendorWait.Tool), marks.all<TurnMark.VendorFailed>().map { it.wait })
    }

    @Test
    fun theAppsOwnLookUpDoesNotBackAClaimThatOttoSavedSomething() = runTest {
        val model = model(listOf(ModelEvent.Text("I've saved your oil change. Your catalyst is wearing out.")), reply)
        assertEquals(listOf("Your catalyst is wearing out."), otto(model, gtiWithACatalystCode).answer(whatsWrong).words())
        assertEquals(ToolClaim.Saved.note, model.asked.last().conversation.last())
    }

    @Test
    fun aTestTheUserSaysIsDoneLooksUpTheSameCodeAgain() = runTest {
        val model = model(reply)
        val otto = otto(model, codes("P0301", "P0171"))
        val done = ModelMessage.UserSaid("Done, I held it at 2,500.")
        otto.answer(ModelMessage.UserSaid("What does the code P0171 mean?")).toList()
        otto.answer(done).toList()
        assertEquals(2, model.asked.size)
        assertEquals(listOf(done) + lookedUp("P0171"), model.asked.last().conversation.takeLast(3))
    }

    @Test
    fun askingWhatCausesTheCodeOttoJustNamedIsAnsweredInOneModelRound() = runTest {
        val model = model(listOf(ModelEvent.Text("Your GTI has P0420.")), reply)
        val otto = otto(model, gtiWithACatalystCode)
        val causes = ModelMessage.UserSaid("What usually causes that?")
        otto.answer(ModelMessage.UserSaid("Okay, it's plugged in.")).toList()
        val guess = otto.speculate(this, causes)
        delay(200)
        assertEquals(listOf("Your catalyst is wearing out."), otto.answer(causes, guess).words())
        assertEquals(2, model.asked.size)
        assertEquals(1, marks.all<TurnMark.SpeculationKept>().size)
        assertEquals(listOf(causes) + lookedUp("P0420"), model.asked.last().conversation.takeLast(3))
    }

    @Test
    fun aTestDoneWithNoLookUpInTheCallIsLeftToTheModel() = runTest {
        val model = model(reply)
        val done = ModelMessage.UserSaid("Done, I held it at 2,500.")
        otto(model, gtiWithACatalystCode).answer(done).toList()
        assertEquals(listOf<ModelMessage>(done), model.firstAsked())
    }

    @Test
    fun aQuestionThatIsNotAboutTheCodesLooksNothingUp() = runTest {
        val model = model(reply)
        val oil = ModelMessage.UserSaid("When is my oil change due?")
        otto(model, gtiWithACatalystCode).answer(oil).toList()
        assertEquals(listOf<ModelMessage>(oil), model.firstAsked())
    }

    @Test
    fun aRecallQuestionIsAnsweredInOneModelRoundWithTheRecallsAlreadyInIt() = runTest {
        val model = model(reply)
        val asked = ModelMessage.UserSaid("Are there any open recalls on my car?")
        otto(model, gti(bothAnswers)).answer(asked).toList()
        assertEquals(listOf(asked) + answered(recalls), model.asked.single().conversation)
    }

    @Test
    fun aCodesPlaybookComesBeforeTheGuidesAskedForInTheSameTurn() = runTest {
        val tools = gti(mapOf("repair_guide" to "No guides."))
        val asked = ModelMessage.UserSaid("What's wrong with my car, and how do I replace the catalytic converter?")
        otto(model(reply), tools).answer(asked).toList()
        assertEquals(listOf(lookUp("P0420"), ModelEvent.ToolCall("repair_guide", emptyMap())), tools.ran)
    }

    @Test
    fun moreCodesThanTheLimitStillLeaveRoomForTheOtherLookUps() = runTest {
        val tools = gti(mapOf("repair_guide" to "No guides.")).also { it.snapshot = codes("P0301", "P0171", "P0420", "P0128") }
        otto(model(reply), tools).answer(ModelMessage.UserSaid("What's wrong with my car, and how do I replace the coils?")).toList()
        assertEquals(listOf("repair_guide"), tools.ran.map { it.name })
    }

    @Test
    fun theFreezeFrameCardShowsOnceTheTurnIsAnsweredAndNotForADroppedGuess() = runTest {
        val asked = ModelMessage.UserSaid("What's in the freeze frame?")
        val otto = otto(model(reply), LiveCarTools(FakeCarReadings(frame = misfireFrame), gtiWithACatalystCode))
        val dropped = otto.speculate(this, asked)
        delay(200)
        dropped.discard(SpeculationLoss.KeptTalking)
        assertEquals(emptyList(), cards.deck.value.cards)
        otto.answer(asked).toList()
        assertEquals(listOf<CallCard>(CallCard.FreezeFrame(misfireFrame)), cards.deck.value.cards)
    }

    @Test
    fun aSlowLookUpRunsAgainWhenTheModelAsksForItAndTheQuickOneBeforeItIsKept() = runTest {
        val model = model(listOf(monitorTests), reply)
        val tools = gti(bothAnswers, takesMsFor = mapOf(monitorTests.name to 150))
        assertEquals(listOf("Your catalyst is wearing out."), otto(model, tools).answer(recallsAndMisfires).words())
        val first = listOf(recallsAndMisfires) + answered(recalls)
        assertEquals(listOf(first, first + answered(monitorTests)), model.asked.map { it.conversation })
        assertEquals(listOf(recalls, monitorTests, monitorTests), tools.ran)
    }

    @Test
    fun theLookUpsShareOneTimeLimit() = runTest {
        val model = model(reply)
        val tools = gti(bothAnswers, takesMsFor = mapOf(recalls.name to 60, monitorTests.name to 60))
        otto(model, tools).answer(recallsAndMisfires).toList()
        assertEquals(listOf(recallsAndMisfires) + answered(recalls), model.firstAsked())
    }

    @Test
    fun aFailedLookUpIsLeftOutAndTheOneAfterItIsKept() = runTest {
        val model = model(reply)
        otto(model, gti(bothAnswers - recalls.name)).answer(recallsAndMisfires).toList()
        assertEquals(listOf(recallsAndMisfires) + answered(monitorTests), model.firstAsked())
        assertEquals(listOf(VendorWait.Tool), marks.all<TurnMark.VendorFailed>().map { it.wait })
    }

    @Test
    fun aRecallLookUpDoesNotBackAClaimThatOttoSavedSomething() = runTest {
        val model = model(listOf(ModelEvent.Text("I've noted that. You have one open recall.")), reply)
        otto(model, gti(bothAnswers)).answer(ModelMessage.UserSaid("Are there any open recalls on my car?")).toList()
        assertEquals(ToolClaim.Saved.note, model.asked.last().conversation.last())
    }
}
