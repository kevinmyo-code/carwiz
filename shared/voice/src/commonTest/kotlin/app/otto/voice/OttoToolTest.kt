package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class OttoToolTest {
    private fun summarize(seconds: String) = ModelEvent.ToolCall("summarize_live_data", mapOf("seconds" to seconds))

    private suspend fun answer(call: ModelEvent.ToolCall, live: LiveWindow) = OttoTool.answer(call, toolPorts(FakeCarReadings(live)), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    @Test
    fun aSummaryForACarThatSupportsNoLiveValueSaysSoPlainly() = runTest {
        val live = LiveWindow(secondsIn(0), LiveState.NothingSupported, emptyList())
        val plainly = "This car reports none of the live values the app can read, so live data is not available for it."
        assertEquals("No live values were recorded in the last 60 s.\n$plainly", answer(summarize("60"), live))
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
    fun aSilentCarsSummaryGivesOnlyTheValuesItReadNotItsNoDataReads() = runTest {
        val noData = "the car's computer did not answer that request; it may not support it"
        val speed = LiveSeries("engine speed", "rpm", 0, listOf(LivePoint.Value(secondsIn(40), 780.0), LivePoint.Failed(secondsIn(55), noData)))
        val coolant = LiveSeries("coolant temperature", "°C", 0, listOf(LivePoint.Failed(secondsIn(55), noData), LivePoint.Failed(secondsIn(58), noData)))
        val silent = LiveState.CarSilent("the adapter answered, but the car's computer did not")
        assertEquals(
            """
            Live values over the last 30 s:
            - engine speed: lowest 780 rpm 20 s ago, highest 780 rpm 20 s ago, newest 780 rpm 20 s ago, 1 readings
            The car is not answering live data requests (the adapter answered, but the car's computer did not). The ignition may be off.
            Values are read one at a time, about a second apart, so they are not simultaneous.
            """.trimIndent(),
            answer(summarize("30"), LiveWindow(secondsIn(60), silent, listOf(speed, coolant))),
        )
    }

    @Test
    fun aSilentCarThatReadNothingInTheWindowSaysOnlyThatItIsNotAnswering() = runTest {
        val coolant = LiveSeries("coolant temperature", "°C", 0, listOf(LivePoint.Failed(secondsIn(58), "the car's computer did not answer that request; it may not support it")))
        val answer = answer(summarize("30"), LiveWindow(secondsIn(60), LiveState.CarSilent("the adapter answered, but the car's computer did not"), listOf(coolant)))
        assertEquals(
            "No live values were recorded in the last 30 s.\nThe car is not answering live data requests (the adapter answered, but the car's computer did not). The ignition may be off.",
            answer,
        )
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
    fun ottoHasNoToolToReadLiveValuesBecauseEachTurnCarriesThem() {
        assertTrue(OttoTool.entries.none { it.toolName == "read_live_data" })
        Units.entries.forEach { assertFalse("read_live_data" in OttoBrief.compose(BriefState(CarSnapshot.NoCar, AdapterSeen.Never, it)).text) }
    }

    @Test
    fun roundingKeepsTheUnitsPrecision() {
        assertEquals(listOf("14.40", "-12.5", "0.45", "1726", "0.0"), listOf(14.4.rounded(2), (-12.5).rounded(1), 0.45.rounded(2), 1726.4.rounded(0), (-0.04).rounded(1)))
    }
}
