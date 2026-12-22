package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class LiveBlockTest {
    private val heading = "Live data the app added to this turn. The user did not say it."

    private fun block(live: LiveWindow) = LiveBlock.of(live).text

    @Test
    fun theBlockGivesTheNewestValueOfEachWithItsAgeAndWhatTheCarDoesNotReport() {
        val live = LiveWindow(secondsIn(10), notOnThisCar, listOf(engineSpeed(8 to 790.0, 9 to 2150.25), coolant(7 to 91.6)))
        assertEquals(
            """
            $heading
            Live values now, newest reading of each:
            - engine speed: 2150 rpm, 1 s ago
            - coolant temperature: 92 °C, 3 s ago
            Not supported by this car: fuel level, mass air flow.
            Values are read one at a time, about a second apart, so they are not simultaneous.
            """.trimIndent(),
            block(live),
        )
    }

    @Test
    fun aNewestReadThatFailedSaysWhyInsteadOfANumber() {
        val speed = LiveSeries("vehicle speed", "mph", 0, listOf(LivePoint.Value(secondsIn(1), 40.0), LivePoint.Failed(secondsIn(2), "no data")))
        val text = block(LiveWindow(secondsIn(2), LiveState.Sampling(emptyList()), listOf(speed)))
        assertTrue("- vehicle speed: not read (no data), 0 s ago" in text)
        assertTrue("40" !in text)
    }

    @Test
    fun theNewestAgeIgnoresAReadThatFailed() {
        val speed = LiveSeries("vehicle speed", "mph", 0, listOf(LivePoint.Value(secondsIn(1), 40.0), LivePoint.Failed(secondsIn(2), "no data")))
        assertEquals(2.seconds, LiveBlock.of(LiveWindow(secondsIn(3), LiveState.Sampling(emptyList()), listOf(speed))).newestAge)
    }

    @Test
    fun valuesFromBeforeALinkDropAreGivenAsTheLastValuesRead() {
        val text = block(LiveWindow(secondsIn(30), LiveState.NoAdapter, listOf(engineSpeed(5 to 800.0))))
        assertTrue(text.startsWith("$heading\nLive data is not available: the adapter is not connected. These are the last values read."))
        assertTrue("- engine speed: 800 rpm, 25 s ago" in text)
    }

    @Test
    fun liveDataThatIsOnButHasNoValueYetNeverReadsAsNormal() {
        val live = LiveBlock.of(LiveWindow(secondsIn(0), LiveState.Sampling(emptyList()), emptyList()))
        assertEquals("$heading\nLive data is on, but no value has been read yet.", live.text)
        assertEquals(null, live.newestAge)
    }

    @Test
    fun liveDataThatIsStillStartingTellsOttoToAnswerFromWhatHeKnows() {
        assertEquals(
            "$heading\nLive data is still starting. Answer from what you already know for now. Fresh values will be ready later in the call.",
            block(LiveWindow(secondsIn(0), LiveState.Starting, emptyList())),
        )
    }

    @Test
    fun anAdapterInAnotherCarNamesThatCarInsteadOfGivingItsValues() {
        assertEquals(
            "$heading\nLive data is not available: the adapter is plugged into another car from the garage, the Accord, so it does not read this car.",
            block(LiveWindow(secondsIn(0), LiveState.InAnotherCar(AdapterReads.GarageCar("Accord")), emptyList())),
        )
    }

    @Test
    fun aCarThatSupportsNoLiveValueSaysSoPlainly() {
        assertEquals(
            "$heading\nThis car reports none of the live values the app can read, so live data is not available for it.",
            block(LiveWindow(secondsIn(0), LiveState.NothingSupported, emptyList())),
        )
    }

    @Test
    fun aSilentCarSaysWhyAndThatTheIgnitionMayBeOff() {
        assertEquals(
            "$heading\nThe car is not answering live data requests (no data). The ignition may be off.",
            block(LiveWindow(secondsIn(0), LiveState.CarSilent("no data"), emptyList())),
        )
    }

    @Test
    fun aSilentCarGivesTheLastValueEachReadNotTheReadsItAnsweredWithNoData() {
        val failed = { second: Int -> LivePoint.Failed(secondsIn(second), "the car's computer did not answer that request; it may not support it") }
        val speed = LiveSeries("engine speed", "rpm", 0, listOf(LivePoint.Value(secondsIn(1), 790.0), failed(5), failed(9)))
        val coolant = LiveSeries("coolant temperature", "°C", 0, listOf(failed(5), failed(9)))
        val silent = LiveState.CarSilent("the adapter answered, but the car's computer did not")
        assertEquals(
            listOf(
                heading,
                "The car is not answering live data requests (the adapter answered, but the car's computer did not). The ignition may be off. These are the last values read.",
                "- engine speed: 790 rpm, 9 s ago",
                "Values are read one at a time, about a second apart, so they are not simultaneous.",
            ),
            block(LiveWindow(secondsIn(10), silent, listOf(speed, coolant))).lines(),
        )
    }

    @Test
    fun aSilentCarThatNeverAnsweredListsNoValue() {
        val coolant = LiveSeries("coolant temperature", "°C", 0, listOf(LivePoint.Failed(secondsIn(9), "the car's computer did not answer that request; it may not support it")))
        val text = block(LiveWindow(secondsIn(10), LiveState.CarSilent("the adapter answered, but the car's computer did not"), listOf(coolant)))
        assertEquals("$heading\nThe car is not answering live data requests (the adapter answered, but the car's computer did not). The ignition may be off.", text)
    }
}
