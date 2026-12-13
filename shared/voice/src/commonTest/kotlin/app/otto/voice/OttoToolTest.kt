package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class OttoToolTest {
    private val readNow = ModelEvent.ToolCall("read_live_data", emptyMap())

    private fun summarize(seconds: String) = ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to seconds))

    private suspend fun answer(call: ModelEvent.ToolCall, live: LiveWindow) = OttoTool.answer(call, toolPorts(FakeCarReadings(live)), Units.UsCustomary, Instant.DISTANT_PAST)

    @Test
    fun readingNowGivesTheNewestValueOfEachWithItsAgeAndWhatTheCarDoesNotReport() = runTest {
        val live = LiveWindow(
            at = secondsIn(10),
            state = notOnThisCar,
            series = listOf(engineSpeed(8 to 790.0, 9 to 2150.25), coolant(7 to 91.6)),
        )
        assertEquals(
            """
            Live values now, newest reading of each:
            - engine speed: 2150 rpm, 1 s ago
            - coolant temperature: 92 °C, 3 s ago
            Not supported by this car: fuel level, mass air flow.
            Values are read one at a time, about a second apart, so they are not simultaneous.
            """.trimIndent(),
            answer(readNow, live),
        )
    }

    @Test
    fun aNewestReadThatFailedSaysWhyInsteadOfANumber() = runTest {
        val speed = LiveSeries("vehicle speed", "mph", 0, listOf(LivePoint.Value(secondsIn(1), 40.0), LivePoint.Failed(secondsIn(2), "no data")))
        val answer = answer(readNow, LiveWindow(secondsIn(2), LiveState.Sampling(emptyList()), listOf(speed)))
        assertTrue("- vehicle speed: not read (no data), 0 s ago" in answer)
        assertTrue("40" !in answer)
    }

    @Test
    fun withNoAdapterOttoHearsThatLiveDataIsNotAvailable() = runTest {
        assertEquals(
            "Live data is not available: the adapter is not connected.",
            answer(readNow, LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())),
        )
    }

    @Test
    fun valuesFromBeforeALinkDropAreGivenAsTheLastValuesRead() = runTest {
        val answer = answer(readNow, LiveWindow(secondsIn(30), LiveState.NoAdapter, listOf(engineSpeed(5 to 800.0))))
        assertTrue(answer.startsWith("Live data is not available: the adapter is not connected. These are the last values read."))
        assertTrue("- engine speed: 800 rpm, 25 s ago" in answer)
    }

    @Test
    fun liveDataThatIsStillStartingTellsOttoToAnswerNowInsteadOfReadingAgain() = runTest {
        assertEquals(
            "Live data is still starting. Answer from what you already know for now. Fresh values will be ready later in the call.",
            answer(readNow, LiveWindow(secondsIn(0), LiveState.Starting, emptyList())),
        )
    }

    @Test
    fun aCarThatSupportsNoLiveValueSaysSoPlainly() = runTest {
        val live = LiveWindow(secondsIn(0), LiveState.NothingSupported, emptyList())
        val plainly = "This car reports none of the live values the app can read, so live data is not available for it."
        assertEquals(plainly, answer(readNow, live))
        assertEquals("No live values were recorded in the last 60 s.\n$plainly", answer(summarize("60"), live))
    }

    @Test
    fun aSilentCarSaysWhyAndThatTheEngineMayBeOff() = runTest {
        val answer = answer(readNow, LiveWindow(secondsIn(0), LiveState.CarSilent("no data"), emptyList()))
        assertEquals("The car is not answering live data requests (no data). The engine may be off.", answer)
    }

    @Test
    fun aSummaryGivesTheLowestHighestAndNewestOfEachValueInsideTheWindowOnly() = runTest {
        val speed = engineSpeed(10 to 6000.0, 40 to 780.0, 50 to 3420.0, 59 to 2150.0)
        val trim = LiveSeries(
            "short term fuel trim bank 1",
            "%",
            1,
            listOf(LivePoint.Value(secondsIn(45), -3.125), LivePoint.Failed(secondsIn(55), "timed out"), LivePoint.Value(secondsIn(58), 7.8125)),
        )
        val live = LiveWindow(secondsIn(60), LiveState.Sampling(emptyList()), listOf(speed, trim))
        assertEquals(
            """
            Live values over the last 30 s:
            - engine speed: lowest 780 rpm 20 s ago, highest 3420 rpm 10 s ago, newest 2150 rpm 1 s ago, 3 readings
            - short term fuel trim bank 1: lowest -3.1 % 15 s ago, highest 7.8 % 2 s ago, newest 7.8 % 2 s ago, 2 readings, 1 of 3 reads failed
            Values are read one at a time, about a second apart, so they are not simultaneous.
            """.trimIndent(),
            answer(summarize("30"), live),
        )
    }

    @Test
    fun aValueThatNeverReadInTheWindowSaysSo() = runTest {
        val speed = LiveSeries("vehicle speed", "mph", 0, listOf(LivePoint.Failed(secondsIn(1), "no data"), LivePoint.Failed(secondsIn(2), "timed out")))
        val answer = answer(summarize("60"), LiveWindow(secondsIn(3), LiveState.Sampling(emptyList()), listOf(speed)))
        assertTrue("- vehicle speed: none of 2 reads worked, the last said timed out" in answer)
    }

    @Test
    fun aSummaryWithNothingRecordedSaysSoAndWhy() = runTest {
        val answer = answer(summarize("60"), LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList()))
        assertEquals("No live values were recorded in the last 60 s.\nLive data is not available: the adapter is not connected.", answer)
    }

    @Test
    fun theSummaryWindowStaysBetweenTenSecondsAndFiveMinutes() = runTest {
        val live = LiveWindow(secondsIn(400), LiveState.Sampling(emptyList()), listOf(engineSpeed(50 to 900.0, 399 to 800.0)))
        assertTrue(answer(summarize("1000"), live).startsWith("Live values over the last 300 s:"))
        assertTrue(answer(summarize("2.0"), live).startsWith("Live values over the last 10 s:"))
    }

    @Test
    fun secondsThatAreNotANumberComeBackAsAnErrorForOtto() = runTest {
        val live = LiveWindow(secondsIn(0), LiveState.Sampling(emptyList()), emptyList())
        assertEquals("No summary: seconds must be a whole number from 10 to 300.", answer(summarize("a while"), live))
        assertEquals("No summary: seconds must be a whole number from 10 to 300.", answer(ModelEvent.ToolCall("summarize_live_data", emptyMap()), live))
    }

    @Test
    fun aToolOttoDoesNotHaveFailsLoudly() = runTest {
        val live = LiveWindow(secondsIn(0), LiveState.NoAdapter, emptyList())
        assertFailsWith<IllegalStateException> { answer(ModelEvent.ToolCall("switch_car", emptyMap()), live) }
    }

    @Test
    fun ottoGetsTheLiveValuesInTheRoundAfterHeAsksForThem() = runTest {
        val model = FakeLanguageModel(TestClock(testScheduler.timeSource), listOf(listOf(readNow), listOf(ModelEvent.Text("Idling at 790."))))
        val live = LiveWindow(secondsIn(9), LiveState.Sampling(emptyList()), listOf(engineSpeed(8 to 790.0)))
        val answerer = ModelAndTools(model, LiveCarTools(live), KnownIssues(FakeVehicleKnowledge()), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {})
        assertEquals(listOf("Idling at 790."), answerer.answer(ModelMessage.UserSaid("What's the idle?")).toList())
        val answered = model.asked.last().conversation.last() as ModelMessage.ToolAnswered
        assertEquals("read_live_data", answered.tool)
        assertTrue("- engine speed: 790 rpm, 1 s ago" in answered.result)
    }

    @Test
    fun roundingKeepsTheUnitsPrecision() {
        assertEquals(listOf("14.40", "-12.5", "0.45", "1726", "0.0"), listOf(14.4.rounded(2), (-12.5).rounded(1), 0.45.rounded(2), 1726.4.rounded(0), (-0.04).rounded(1)))
    }
}
