package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class BackgroundToolsCallTest {
    private val findPort = ModelEvent.ToolCall("find_obd_port", emptyMap())
    private val onIt = listOf(ModelEvent.Text("I'm looking that up, keep talking."))
    private val toldUnprompted = "The port is under the dash."
    private val portFound = "under the dash, left of the steering column"

    private class PortCall(val model: FakeLanguageModel, val speechOut: FakeSpeechOut, val coordinator: CallCoordinator)

    private fun TestScope.portCall(turns: ScriptedTurns, heard: List<String>, vararg rounds: List<ModelEvent>): PortCall {
        val clock = TestClock(testScheduler.timeSource)
        val model = FakeLanguageModel(clock, rounds.toList())
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val tools = FakeCarTools(mapOf("find_obd_port" to portFound), snapshot = civicWithTwoCodes, takesMsFor = mapOf("find_obd_port" to 8_000))
        val answerer = ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC })
        val speechOut = FakeSpeechOut(clock)
        return PortCall(model, speechOut, CallCoordinator(ScriptedVoice(quiet(3_200)), turns, FakeSpeechToText(clock, heard = heard), answerer, speechOut, timer))
    }

    @Test
    fun aLookupThatLandsWhileTheLineIsQuietIsToldOnceUnprompted() = runTest {
        val turns = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early), 40_000L to TurnEvent.MicCut)
        val call = portCall(turns, listOf("Where's the port?"), listOf(findPort), onIt, listOf(ModelEvent.Text(toldUnprompted)))
        call.coordinator.call()
        assertEquals(1, call.speechOut.spoken.count { it == toldUnprompted }, "spoken ${call.speechOut.spoken}")
        assertEquals(3, call.model.asked.size)
        val unprompted = call.model.asked.last().conversation
        assertEquals(ModelMessage.AppNoticed.ToolsBack, unprompted[unprompted.lastIndex - 1])
        assertTrue(portFound in (unprompted.last() as ModelMessage.AppRan).text)
    }

    @Test
    fun aLookupThatLandsWhileTheUserTalksIsToldOnTheirTurnAndNotAgain() = runTest {
        val turns = ScriptedTurns(
            1_000L to TurnEvent.UserStarted(),
            2_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            9_000L to TurnEvent.UserStarted(),
            12_000L to TurnEvent.UserFinished(TurnEndReason.Early),
            40_000L to TurnEvent.MicCut,
        )
        val answer = listOf(ModelEvent.Text("By the way, the port is under the dash. Oil is due in May."))
        val call = portCall(turns, listOf("Where's the port?", "When is the oil due?"), listOf(findPort), onIt, answer, listOf(ModelEvent.Text(toldUnprompted)))
        call.coordinator.call()
        assertEquals(3, call.model.asked.size)
        val told = call.model.asked.last().conversation.last() as ModelMessage.AppRan
        assertTrue(portFound in told.text && "by the way" in told.text, told.text)
        assertTrue(call.speechOut.spoken.none { it == toldUnprompted }, "spoken ${call.speechOut.spoken}")
    }

    @Test
    fun hangingUpWhileALookupRunsEndsTheCallAndTellsNothing() = runTest {
        val turns = ScriptedTurns(1_000L to TurnEvent.UserStarted(), 2_000L to TurnEvent.UserFinished(TurnEndReason.Early), 60_000L to TurnEvent.MicCut)
        val call = portCall(turns, listOf("Where's the port?"), listOf(findPort), onIt, listOf(ModelEvent.Text(toldUnprompted)))
        val calling = launch { call.coordinator.call() }
        delay(6_000)
        assertTrue("I'm looking that up, keep talking." in call.speechOut.spoken, "spoken ${call.speechOut.spoken}")
        calling.cancelAndJoin()
        delay(60_000)
        assertEquals(2, call.model.asked.size)
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }
}
