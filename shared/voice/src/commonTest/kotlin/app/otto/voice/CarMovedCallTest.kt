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

    private suspend fun TestScope.spokenWhenTheAdapterReads(reads: AdapterReads, car: CarSnapshot = civicWithTwoCodes): List<String> {
        val clock = TestClock(testScheduler.timeSource)
        val timer = TurnTimer(testScheduler.timeSource, RecordedMarks())
        val tools = FakeCarTools(emptyMap(), snapshot = car, adapter = AdapterSeen.ConnectedNow("OBDLink CX", reads))
        val answerer = ModelAndTools(
            FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text(offer)))),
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
        val coordinator = CallCoordinator(ScriptedVoice(quiet(3_200)), quietLine, FakeSpeechToText(clock, heard = emptyList()), answerer, speechOut, timer)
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
    fun ottoSaysNothingOnceTheCallIsAboutTheCarTheAdapterIsIn() = runTest {
        assertEquals(0, offers(spokenWhenTheAdapterReads(AdapterReads.ThisCar)))
    }
}
