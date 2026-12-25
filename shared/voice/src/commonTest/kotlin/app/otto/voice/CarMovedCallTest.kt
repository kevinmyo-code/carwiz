package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CarMovedCallTest {
    private val offer = "The adapter is in your F-150. Want to switch?"
    private val quietLine = ScriptedTurns(40_000L to TurnEvent.MicCut)

    private suspend fun TestScope.spokenWhenTheAdapterReads(reads: AdapterReads, car: CarSnapshot = civicWithTwoCodes): List<String> =
        spoken(reads, car, listOf(listOf(ModelEvent.Text(offer))), heard = emptyList(), turns = quietLine)

    private suspend fun TestScope.spoken(reads: AdapterReads, car: CarSnapshot, replies: List<List<ModelEvent>>, heard: List<String>, turns: ScriptedTurns): List<String> {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val tools = FakeCarTools(emptyMap(), snapshot = car, adapter = AdapterSeen.ConnectedNow("OBDLink CX", reads))
        val answerer = ModelAndTools(
            FakeLanguageModel(clock, replies),
            tools,
            KnownIssues(FakeVehicleKnowledge()),
            FakeMemory(),
            timer,
            unusedConsultant,
            {},
            SaveConfirmations(Random(1)),
            unusedFeedback,
            { TimeZone.UTC },
        )
        val speechOut = FakeSpeechOut(clock)
        val coordinator = CallCoordinator(ScriptedVoice(quiet(3_200)), turns, FakeSpeechToText(clock, heard = heard), answerer, speechOut, timer)
        launch {
            delay(10_000)
            coordinator.carMoved()
        }
        coordinator.call()
        return speechOut.spoken
    }

    private fun offers(spoken: List<String>) = spoken.joinToString(" ").split("The adapter is in your F-150.").size - 1

    @Test
    fun ottoOffersToSwitchOnceWhenTheAdapterIsInAnotherCar() = runTest {
        assertEquals(1, offers(spokenWhenTheAdapterReads(AdapterReads.UnknownCar("2016 Ford F-150"))))
    }

    @Test
    fun ottoOffersToSwitchToACarOfTheGarage() = runTest {
        assertEquals(1, offers(spokenWhenTheAdapterReads(AdapterReads.GarageCar("Truck"))))
    }

    @Test
    fun ottoDoesNotAskAgainWhenConnectingInTheCallAlreadyAsked() = runTest {
        val says = listOf(ModelEvent.Text(offer))
        val userAsksToConnect = ScriptedTurns(4_000L to TurnEvent.UserStarted(), 5_000L to TurnEvent.UserFinished(TurnEndReason.Early), 40_000L to TurnEvent.MicCut)
        val spoken = spoken(
            AdapterReads.UnknownCar(mayBeThisCar = true),
            civicWithTwoCodes,
            listOf(listOf(ModelEvent.ToolCall("connect_adapter", emptyMap())), says, says),
            heard = listOf("Connect to my car."),
            turns = userAsksToConnect,
        )
        assertEquals(1, offers(spoken))
    }

    @Test
    fun ottoSaysNothingOnceTheCallIsAboutTheCarTheAdapterIsIn() = runTest {
        assertEquals(0, offers(spokenWhenTheAdapterReads(AdapterReads.ThisCar)))
    }
}
