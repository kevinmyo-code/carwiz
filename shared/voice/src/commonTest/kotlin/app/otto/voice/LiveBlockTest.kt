package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class LiveBlockTest {
    private val heading = "Live data the app added to this turn. The user did not say it."

    private val meaningOnly = "The numbers are left out on purpose. When the user asks how the car is doing and nothing is off, say so in a few words, and do not go through the readings. " +
        "When the user wants a number, call summarize_live_data."
    private val withNumber = "The user asked about the reading that has a number. Say what it means first, then that number, rounded."

    private fun block(live: LiveWindow, said: String? = null) = live.note(said).text

    private fun gauge(name: String, unit: String, value: Double, meaning: GaugeMeaning? = null, decimals: Int = 0, signed: Boolean = false) =
        LiveSeries(name, unit, decimals, listOf(LivePoint.Value(secondsIn(9), value)), signed, meaning?.let { JudgedReading(it, value) })

    private val idling = LiveWindow(
        secondsIn(10),
        LiveState.Sampling(notSupported = listOf("fuel level", "throttle position")),
        listOf(
            gauge("engine load", "%", 22.0),
            gauge("coolant temperature", "°F", 187.0, GaugeMeaning.Normal),
            gauge("long term fuel trim bank 1", "%", 3.1, GaugeMeaning.Normal, decimals = 1, signed = true),
            gauge("engine speed", "rpm", 740.0, GaugeMeaning.IdlesNormally),
            gauge("vehicle speed", "mph", 0.0, GaugeMeaning.Standing),
            gauge("timing advance", "° before top dead center", 9.0),
            LiveSeries("mass air flow", "g/s", 1, listOf(LivePoint.Failed(secondsIn(9), "timed out"))),
        ),
    )

    @Test
    fun aGaugeTheUserAskedAboutHasItsMeaningAndItsNumberAndEveryOtherOnlyItsMeaning() {
        assertEquals(
            """
            $heading
            What the live readings mean right now:
            - coolant temperature: normal, 187 °F
            - long term fuel trim bank 1: normal
            - engine speed: idling normally
            - vehicle speed: standing still
            - mass air flow: not read (timed out)
            Also read, with no normal range to judge them by: engine load, timing advance.
            $withNumber
            """.trimIndent(),
            block(idling, "How hot is it?"),
        )
    }

    @Test
    fun wordsThatAskAboutNoGaugeGetNoNumberAtAll() {
        listOf(null, "It shakes when I stop.").forEach { said ->
            val text = block(idling, said)
            assertTrue(text.endsWith("\n$meaningOnly"), text)
            assertTrue("- coolant temperature: normal\n" in text, text)
            assertTrue(listOf("187", "3.1", "740", "22", "9").none { it in text }, text)
        }
    }

    @Test
    fun aReadingTheCarLacksIsNamedOnlyWhenTheUserAsksAboutIt() {
        val asked = block(idling, "How much gas is left in the tank?")
        assertTrue("\nNot supported by this car: fuel level.\n$meaningOnly" in asked, asked)
        listOf(null, "It shakes when I stop.", "How hot is it?").forEach { said ->
            val text = block(idling, said)
            assertTrue("Not supported" !in text && "fuel level" !in text, text)
        }
    }

    @Test
    fun aQuestionAboutTwoGaugesGivesTheOneTheCarHasAndNamesTheOneItLacks() {
        val text = block(idling, "How hot is it, and how much gas is left?")
        assertTrue("- coolant temperature: normal, 187 °F\n" in text, text)
        assertTrue("\nNot supported by this car: fuel level.\n$withNumber" in text, text)
    }

    @Test
    fun aGaugeThatHasOneOfItsReadingsHidesNoOtherGaugeTheCarLacks() {
        val oneBank = idling.copy(state = LiveState.Sampling(listOf("long term fuel trim bank 2", "fuel level")))
        val text = block(oneBank, "How are my fuel trims and my fuel level?")
        assertTrue("- long term fuel trim bank 1: normal, +3.1 %\n" in text, text)
        assertTrue("\nNot supported by this car: fuel level.\n" in text, text)
    }

    @Test
    fun anEngineWithOneBankGivesItsTrimsAndNeverNamesTheSecondBank() {
        val oneBank = idling.copy(state = LiveState.Sampling(listOf("short term fuel trim bank 2", "long term fuel trim bank 2")))
        val text = block(oneBank, "How do my fuel trims look?")
        assertTrue("- long term fuel trim bank 1: normal, +3.1 %\n" in text, text)
        assertTrue("Not supported" !in text && "bank 2" !in text, text)
    }

    @Test
    fun aReadingTheCarHasCountsEvenWhenItsLastReadFailed() {
        val trim = LiveSeries("long term fuel trim bank 1", "%", 1, listOf(LivePoint.Failed(secondsIn(9), "timed out")), signed = true)
        val live = LiveWindow(secondsIn(10), LiveState.Sampling(listOf("long term fuel trim bank 2")), listOf(trim))
        assertEquals(
            "$heading\nWhat the live readings mean right now:\n- long term fuel trim bank 1: not read (timed out)",
            block(live, "How do my fuel trims look?"),
        )
    }

    @Test
    fun askingForAllTheReadingsGivesTheOnesTheCarHasAndOnlyTheSummaryNamesTheRest() {
        val text = block(idling, "What are all the readings?")
        assertTrue("- engine load: 22 %\n" in text, text)
        assertTrue("Not supported" !in text, text)
        assertTrue("Not supported by this car: fuel level, throttle position.\n" in LiveReport.summary(idling, 30), LiveReport.summary(idling, 30))
    }

    @Test
    fun aGaugeWithNoMeaningGivesItsNumberWhenTheUserAsksAboutIt() {
        val text = block(idling, "What's the engine load?")
        assertTrue("- engine load: 22 %\n" in text, text)
        assertTrue("Also read, with no normal range to judge them by: timing advance." in text, text)
        assertTrue(text.endsWith("\n$withNumber"), text)
    }

    @Test
    fun aNumberKeepsItsSign() {
        assertTrue("- long term fuel trim bank 1: normal, +3.1 %\n" in block(idling, "How are my fuel trims?"))
    }

    @Test
    fun theNumberBesideAMeaningIsTheOneThatWasJudgedAndTheSummaryKeepsTheRealReadings() {
        val spiking = LiveSeries(
            "short term fuel trim bank 1",
            "%",
            1,
            listOf(LivePoint.Value(secondsIn(8), 1.6), LivePoint.Value(secondsIn(9), 25.0)),
            signed = true,
            judged = JudgedReading(GaugeMeaning.Normal, 2.8, averaged = true),
        )
        val live = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(spiking))
        assertTrue("- short term fuel trim bank 1: normal, averaging +2.8 %\n" in block(live, "How are my fuel trims?"), block(live, "How are my fuel trims?"))
        assertTrue("lowest +1.6 % 2 s ago, highest +25.0 % 1 s ago, newest +25.0 % 1 s ago" in LiveReport.summary(live, 30), LiveReport.summary(live, 30))
    }

    @Test
    fun aNewestReadThatFailedSaysWhyInsteadOfANumberAndClosesWithNothingToSay() {
        val speed = LiveSeries("vehicle speed", "mph", 0, listOf(LivePoint.Value(secondsIn(1), 40.0), LivePoint.Failed(secondsIn(2), "no data")))
        assertEquals(
            "$heading\nWhat the live readings mean right now:\n- vehicle speed: not read (no data)",
            block(LiveWindow(secondsIn(2), LiveState.Sampling(emptyList()), listOf(speed)), "How fast am I going?"),
        )
    }

    @Test
    fun theNewestAgeIgnoresAReadThatFailed() {
        val speed = LiveSeries("vehicle speed", "mph", 0, listOf(LivePoint.Value(secondsIn(1), 40.0), LivePoint.Failed(secondsIn(2), "no data")))
        assertEquals(2.seconds, LiveWindow(secondsIn(3), LiveState.Sampling(emptyList()), listOf(speed)).note().newestAge)
    }

    @Test
    fun valuesFromBeforeALinkDropAreGivenAsTheLastReadingsWithTheirAge() {
        val speed = engineSpeed(5 to 800.0).copy(judged = JudgedReading(GaugeMeaning.EngineRunning, 800.0))
        val live = LiveWindow(secondsIn(30), LiveState.NoAdapter, listOf(speed, coolant(3 to 92.0).copy(judged = JudgedReading(GaugeMeaning.Normal, 92.0))))
        val state = "$heading\nLive data is not available: the adapter is not connected. These are the last readings, 25 s old."
        assertEquals("$state\n- engine speed: running\n- coolant temperature: normal\n$meaningOnly", block(live))
        assertEquals("$state\n- engine speed: running, 800 rpm\n- coolant temperature: normal\n$withNumber", block(live, "What were the revs?"))
    }

    @Test
    fun liveDataThatIsOnButHasNoValueYetNeverReadsAsNormal() {
        val live = LiveWindow(secondsIn(0), LiveState.Sampling(emptyList()), emptyList()).note()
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
        val speed = LiveSeries("engine speed", "rpm", 0, listOf(LivePoint.Value(secondsIn(1), 790.0), failed(5), failed(9)), judged = JudgedReading(GaugeMeaning.IdlesNormally, 790.0))
        val coolant = LiveSeries("coolant temperature", "°C", 0, listOf(failed(5), failed(9)))
        val silent = LiveState.CarSilent("the adapter answered, but the car's computer did not")
        assertEquals(
            listOf(
                heading,
                "The car is not answering live data requests (the adapter answered, but the car's computer did not). The ignition may be off. These are the last readings, 9 s old.",
                "- engine speed: idling normally",
                meaningOnly,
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
