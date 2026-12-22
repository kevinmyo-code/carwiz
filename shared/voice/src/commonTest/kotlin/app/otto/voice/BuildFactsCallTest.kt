package app.otto.voice

import app.otto.model.Build
import app.otto.model.BuildFacts
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.EngineForm
import app.otto.model.Plant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class BuildFactsCallTest {
    private class Told(private val refusal: Exception? = null) : BuildFactsBook {
        val cars = mutableListOf<CarId>()

        override suspend fun told(car: CarId) {
            refusal?.let { throw it }
            cars += car
        }
    }

    private class Call(scope: TestScope, book: BuildFactsBook, car: CarSnapshot = owed, turns: List<Pair<Long, TurnEvent>> = emptyList(), textOnly: Boolean = false) {
        private val clock = TestClock(scope.testScheduler.timeSource)
        val marks = RecordedMarks()
        private val timer = TurnTimer(scope.testScheduler.timeSource, marks)
        val coordinator = CallCoordinator(
            ScriptedVoice(quiet(8_000)),
            ScriptedTurns(*turns.toTypedArray()),
            FakeSpeechToText(clock, heard = listOf("Hold on.")),
            ModelAndTools(FakeLanguageModel(clock, listOf(listOf(ModelEvent.Text("Sure.")))), FakeCarTools(snapshot = car), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), timer, unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }),
            SentenceSpeech(FakeTextToSpeech(clock), FakeSpeaker(clock, audioMs = SENTENCE_MS), ClipPicker(ringOnly, Random(1)), timer),
            timer,
            textOnly = { textOnly },
            builds = book,
        )

        val said: List<String> get() = coordinator.transcript.value.filter { it.who == TranscriptLine.Who.Otto }.map { it.text }
    }

    @Test
    fun theCallOpensWithTheFactsAndTheyAreMarkedToldForThatCar() = runTest {
        val book = Told()
        val call = Call(this, book)
        call.coordinator.call()
        assertTrue(call.said[1].startsWith("I looked up your GTI. It was built in Puebla, Mexico,"), "said ${call.said}")
        assertEquals(listOf(gtiId), book.cars)
        assertEquals(listOf<TurnMark>(TurnMark.BuildFactsTold), call.marks.all<TurnMark.BuildFactsTold>())
    }

    @Test
    fun hangingUpBeforeTheLastFactIsHeardLeavesTheFactsDue() = runTest {
        val book = Told()
        val call = Call(this, book)
        val calling = launch { call.coordinator.call() }
        delay(LAST_FACT_HEARD_MS - 200)
        assertTrue(call.said.size > 1, "said ${call.said}")
        calling.cancel()
        calling.join()
        assertEquals(emptyList(), book.cars)
    }

    @Test
    fun hangingUpOnceTheLastFactIsHeardKeepsThemTold() = runTest {
        val book = Told()
        val call = Call(this, book)
        val calling = launch { call.coordinator.call() }
        delay(LAST_FACT_HEARD_MS + 200)
        calling.cancel()
        calling.join()
        assertEquals(listOf(gtiId), book.cars)
    }

    @Test
    fun cuttingOttoOffBeforeTheLastFactLeavesTheFactsDue() = runTest {
        val book = Told()
        val at = LAST_FACT_HEARD_MS - 500
        Call(this, book, turns = listOf(at to TurnEvent.BargeIn, at to TurnEvent.UserStarted(), at + 800 to TurnEvent.UserFinished(TurnEndReason.Early))).coordinator.call()
        assertEquals(emptyList(), book.cars)
    }

    @Test
    fun aCallInTextShowsTheFactsAndMarksThemTold() = runTest {
        val book = Told()
        Call(this, book, textOnly = true).coordinator.call()
        assertEquals(listOf(gtiId), book.cars)
    }

    @Test
    fun aCarWithNothingOwedMarksNothing() = runTest {
        val book = Told()
        Call(this, book, car = gtiWithACatalystCode).coordinator.call()
        assertEquals(emptyList(), book.cars)
    }

    @Test
    fun aMarkThatCannotBeSavedIsLoggedAndTheCallCarriesOn() = runTest {
        val call = Call(this, Told(refusal = IllegalStateException("disk full")))
        call.coordinator.call()
        assertEquals(listOf(TurnMark.BuildFactsNotSaved("IllegalStateException")), call.marks.all<TurnMark.BuildFactsNotSaved>())
        assertEquals(CallState.Ended, call.coordinator.state.value)
    }

    private companion object {
        const val RING_MS = 800L
        const val SENTENCE_MS = 1_000L
        const val LAST_FACT_HEARD_MS = RING_MS + 3 * SENTENCE_MS
        val ringOnly = FakeClipLibrary(mapOf(ClipKind.Ring to listOf(clip("ring_1"))))
        val owed = gtiWithACatalystCode.copy(
            setup = gtiWithACatalystCode.setup.copy(
                buildToTell = BuildFacts("GTI", Engine.Combustion(2.0, 4), Build(plant = Plant("Puebla", null, "Mexico"), horsepower = 228, engineForm = EngineForm.V)),
            ),
        )
    }
}
