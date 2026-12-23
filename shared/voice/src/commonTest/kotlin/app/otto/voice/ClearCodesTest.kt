package app.otto.voice

import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ClearCodesTest {
    private val log = mutableListOf<String>()
    private val askToClear = ModelMessage.UserSaid("Can you clear the check engine light?")
    private val yes = ModelMessage.UserSaid("Yes.")
    private val clearCall = listOf(ModelEvent.ToolCall(OttoTool.ClearCodes.toolName, emptyMap()))
    private val okay = listOf(ModelEvent.Text("Okay."))
    private val cleared = ClearOutcome.Sent(ClearSent.Cleared)

    private class ClearingCarTools(
        var check: ClearStart = ClearStart.Ready(listOf("P0420")),
        var outcome: ClearOutcome = ClearOutcome.Sent(ClearSent.Cleared),
        private val takesMs: Long = 0,
    ) : CarTools by FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.ConnectedNow("OBDLink CX")) {
        var checks = 0
        var clears = 0

        override suspend fun clearCheck(): ClearStart = check.also { checks++ }

        override suspend fun clearCodes(): ClearOutcome = outcome.also {
            clears++
            delay(takesMs)
        }
    }

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: LanguageModel, tools: CarTools) = ModelAndTools(
        model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecentTurnMarks()), unusedConsultant, log::add,
        SaveConfirmations(Random(1)), FeedbackTool(FakeFeedbackBox(), RecentTurnMarks(), log::add),
        { TimeZone.UTC },
    )

    private fun FakeLanguageModel.toolResults() = asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().map { it.result }

    @Test
    fun theAskIsTheAppsFixedWarningAndNothingIsClearedYet() = runTest {
        val tools = ClearingCarTools()
        val model = model(clearCall)
        assertEquals(listOf(ClearWords.ask(listOf("P0420"))), answerer(model, tools).answer(askToClear).words())
        assertEquals(1, model.asked.size)
        assertEquals(1, tools.checks)
        assertEquals(0, tools.clears)
    }

    @Test
    fun theAskNamesTheStoredCodesAndTheToolResultNamesNone() = runTest {
        val model = model(clearCall, okay)
        val answerer = answerer(model, ClearingCarTools(check = ClearStart.Ready(listOf("P0420", "P0171"))))
        val ask = answerer.answer(askToClear).words().single()
        assertEquals(
            "It's holding P0420 and P0171. If I clear them, the saved snapshot goes too, and it could fail an emissions test until you've driven it a while. " +
                "If the problem's still there, the light comes back. Want me to clear them?",
            ask,
        )
        answerer.answer(ModelMessage.UserSaid("What do they mean?")).words()
        assertTrue(model.toolResults().none { Regex("[PCBU][0-9]{4}").containsMatchIn(it) }, "${model.toolResults()}")
    }

    @Test
    fun oneStoredCodeIsCalledIt() {
        assertEquals(
            "It's holding P0420. If I clear it, the saved snapshot goes too, and it could fail an emissions test until you've driven it a while. " +
                "If the problem's still there, the light comes back. Want me to clear it?",
            ClearWords.ask(listOf("P0420")),
        )
    }

    @Test
    fun aPlainYesOnTheNextTurnClearsAndSpeaksWhatTheReReadSaidWithNoModelRound() = runTest {
        val tools = ClearingCarTools()
        val model = model(clearCall, okay)
        val answerer = answerer(model, tools)
        answerer.answer(askToClear).words()
        assertEquals(listOf(ClearWords.line(cleared)), answerer.answer(yes).words())
        assertEquals(1, tools.clears)
        assertEquals(1, model.asked.size)
        answerer.answer(ModelMessage.UserSaid("Thanks.")).words()
        assertEquals(listOf(ClearWords.result(cleared)), model.toolResults())
        assertEquals(listOf("clear_codes asked", "clear_codes outcome=Cleared"), log)
    }

    @Test
    fun theClearedLineSaysTheCodesAreGoneNotThatTheFaultIsFixed() {
        val line = ClearWords.line(cleared)
        assertTrue("no codes now" in line && "doesn't mean it's fixed" in line && "the light comes back" in line, line)
    }

    @Test
    fun aClearThatTakesAWhileSaysHeIsOnIt() = runTest {
        val tools = ClearingCarTools(takesMs = 3_000)
        val answerer = answerer(model(clearCall), tools)
        answerer.answer(askToClear).words()
        assertEquals(listOf(OttoBrief.ON_IT, "\n", ClearWords.line(cleared)), answerer.answer(yes).words())
    }

    @Test
    fun aNoClearsNothingAndTheModelAnswers() = runTest {
        val tools = ClearingCarTools()
        val model = model(clearCall, okay)
        val answerer = answerer(model, tools)
        answerer.answer(askToClear).words()
        assertEquals(listOf("Okay."), answerer.answer(ModelMessage.UserSaid("No, leave them.")).words())
        assertEquals(0, tools.clears)
        assertEquals(listOf(ClearWords.NOT_CLEARED), model.toolResults())
        assertEquals("clear_codes dropped", log.last())
    }

    @Test
    fun aYesOnALaterTurnClearsNothing() = runTest {
        val tools = ClearingCarTools()
        val answerer = answerer(model(clearCall, okay, okay), tools)
        answerer.answer(askToClear).words()
        answerer.answer(ModelMessage.UserSaid("What does that code mean?")).words()
        assertEquals(listOf("Okay."), answerer.answer(yes).words())
        assertEquals(0, tools.clears)
    }

    @Test
    fun aBargeInDuringTheAskVoidsIt() = runTest {
        val tools = ClearingCarTools()
        val answerer = answerer(model(clearCall, okay), tools)
        answerer.answer(askToClear).words()
        answerer.interrupted()
        assertEquals(listOf("Okay."), answerer.answer(yes).words())
        assertEquals(0, tools.clears)
        assertEquals("clear_codes voided", log.last())
    }

    @Test
    fun aStopBeforeTheAskIsToldToTheModelAndNothingIsAsked() = runTest {
        listOf(ClearStop.NothingStored, ClearStop.Moving, ClearStop.SpeedUnknown, ClearStop.GuestCar).forEach { stop ->
            val tools = ClearingCarTools(check = ClearStart.Stopped(stop))
            val model = model(clearCall, listOf(ModelEvent.Text("Nothing to do.")), okay)
            val answerer = answerer(model, tools)
            assertEquals(listOf("Nothing to do."), answerer.answer(askToClear).words())
            assertEquals(listOf(ClearWords.told(stop)), model.toolResults())
            answerer.answer(yes).words()
            assertEquals(0, tools.clears)
        }
    }

    @Test
    fun aStopFoundOnTheYesTurnIsSpokenAndNothingIsSent() = runTest {
        val tools = ClearingCarTools(outcome = ClearOutcome.Stopped(ClearStop.Moving))
        val answerer = answerer(model(clearCall), tools)
        answerer.answer(askToClear).words()
        assertEquals(listOf(ClearStop.Moving.line), answerer.answer(yes).words())
    }

    @Test
    fun aStopForNoCarOrNoSpeedSaysWhyNothingWasClearedAndWhatToDoNext() = runTest {
        mapOf(
            ClearStop.NoCar to "There's no car in the app yet, so I can't clear any codes. Scan your car first, then ask me again.",
            ClearStop.SpeedUnknown to "The car didn't tell me its speed, so I can't be sure you're parked, and I didn't clear anything. Park with the ignition on and ask me again.",
        ).forEach { (stop, line) ->
            val answerer = answerer(model(clearCall), ClearingCarTools(outcome = ClearOutcome.Stopped(stop)))
            answerer.answer(askToClear).words()
            assertEquals(listOf(line), answerer.answer(yes).words())
        }
    }

    @Test
    fun codesThatCameBackAreNamedInTheLine() = runTest {
        val outcome = ClearOutcome.Sent(ClearSent.CameBack(listOf("P0420", "P0133")))
        val answerer = answerer(model(clearCall), ClearingCarTools(outcome = outcome))
        answerer.answer(askToClear).words()
        val line = answerer.answer(yes).words().single()
        assertEquals("I tried, but P0420 and P0133 are still there. So the problem is too, and it needs fixing before a clear will stick.", line)
    }

    @Test
    fun oneCodeThatCameBackIsStillThere() {
        val line = ClearWords.line(ClearOutcome.Sent(ClearSent.CameBack(listOf("P0420"))))
        assertEquals("I tried, but P0420 is still there. So the problem is too, and it needs fixing before a clear will stick.", line)
    }

    @Test
    fun anUnconfirmedClearSaysItCannotTell() = runTest {
        val outcome = ClearOutcome.Sent(ClearSent.Unconfirmed)
        val answerer = answerer(model(clearCall), ClearingCarTools(outcome = outcome))
        answerer.answer(askToClear).words()
        assertEquals(listOf(ClearWords.line(outcome)), answerer.answer(yes).words())
    }

    @Test
    fun aGuestCarIsRefusedBeforeTheGarageIsAsked() = runTest {
        val garage = ClearingCarTools()
        val tools = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar.NoDetails))
        assertEquals(ClearStart.Stopped(ClearStop.GuestCar), tools.clearCheck())
        assertEquals(ClearOutcome.Stopped(ClearStop.GuestCar), tools.clearCodes())
        assertEquals(0, garage.checks + garage.clears)
    }

    @Test
    fun aLaterCallKnowsTheUserClearedTheCodes() {
        val clear = LastClear(Instant.parse("2026-12-10T18:00:00Z"), listOf("P0420"), ClearSent.Cleared)
        val car = gtiNotSetUp.copy(setup = gtiNotSetUp.setup.copy(lastClear = clear))
        val facts = OttoBrief.facts(car, AdapterSeen.Before, "", Recall.Off, Units.UsCustomary, TimeZone.UTC)
        assertTrue("- Codes cleared: the user had you clear P0420 on 2026-12-10" in facts, facts)
    }
}
