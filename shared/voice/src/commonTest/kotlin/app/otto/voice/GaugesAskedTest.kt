package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class GaugesAskedTest {
    private val names = listOf(
        "engine load", "coolant temperature", "short term fuel trim bank 1", "long term fuel trim bank 1", "engine speed", "vehicle speed",
        "timing advance", "intake air temperature", "mass air flow", "throttle position", "oxygen sensor bank 1 sensor 2",
        "oxygen sensor bank 1 sensor 1 lambda", "fuel level", "control module voltage",
    )
    private val live = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), names.map { LiveSeries(it, "", 0, listOf(LivePoint.Value(secondsIn(9), 1.0))) })

    private fun asked(said: String?, before: List<ModelMessage> = emptyList(), live: LiveWindow = this.live) = GaugesAsked.of(live, said, before).readings

    @Test
    fun everydayWordsNameTheirGauges() {
        mapOf(
            "How hot is it?" to setOf("coolant temperature"),
            "Is it overheating" to setOf("coolant temperature"),
            "What are my REVS at?" to setOf("engine speed"),
            "Does it idle okay?" to setOf("engine speed"),
            "How fast am I going?" to setOf("vehicle speed"),
            "Is my battery charging?" to setOf("control module voltage"),
            "How do my fuel trims look?" to setOf("short term fuel trim bank 1", "long term fuel trim bank 1"),
            "Is it running lean?" to setOf("short term fuel trim bank 1", "long term fuel trim bank 1"),
            "How much gas is left in the tank?" to setOf("fuel level"),
            "How much gas is left?" to setOf("fuel level"),
            "Is there any fuel left?" to setOf("fuel level"),
            "What does the O2 sensor say?" to setOf("oxygen sensor bank 1 sensor 2", "oxygen sensor bank 1 sensor 1 lambda"),
            "Is the air/fuel ratio right?" to setOf("oxygen sensor bank 1 sensor 2", "oxygen sensor bank 1 sensor 1 lambda"),
            "What's the engine load?" to setOf("engine load"),
            "Where's the throttle?" to setOf("throttle position"),
            "Check the ignition timing." to setOf("timing advance"),
            "Is the MAF okay?" to setOf("mass air flow"),
            "How warm is the intake air?" to setOf("intake air temperature"),
            "Check the coolant and the voltage." to setOf("coolant temperature", "control module voltage"),
        ).forEach { (said, gauges) -> assertEquals(gauges, asked(said), said) }
    }

    @Test
    fun onlyWholeWordsNameAGauge() {
        listOf("I need a new photo.", "It's an attempt.", "It trimmed the hedge.", "Is it cleaner?", "The car feels rough.").forEach { assertEquals(emptySet(), asked(it), it) }
    }

    @Test
    fun askingForTheReadingsNamesThemAll() {
        listOf("Give me the numbers.", "What are the readings?", "Read me the live data.").forEach { assertEquals(names.toSet(), asked(it), it) }
        assertEquals(setOf("coolant temperature"), asked("What's the coolant reading?"))
    }

    private val hotTalk = listOf(ModelMessage.UserSaid("Is it running hot?"), ModelMessage.OttoSaid("No, that's normal."))
    private val coolantTalk = listOf(ModelMessage.UserSaid("How's the car doing?"), ModelMessage.OttoSaid("The coolant is a little high."))

    @Test
    fun aNumberAskedForWithoutAGaugeMeansTheGaugesOfTheLastExchange() {
        listOf("How high?", "What is it at?", "What’s it now?", "Exactly how many degrees?").forEach {
            assertEquals(setOf("coolant temperature"), asked(it, hotTalk), it)
            assertEquals(setOf("coolant temperature"), asked(it, coolantTalk), it)
        }
    }

    @Test
    fun aGaugeFromBeforeTheLastExchangeIsForgotten() {
        val later = hotTalk + ModelMessage.UserSaid("Nice day out.") + ModelMessage.OttoSaid("Sure is.")
        assertEquals(emptySet(), asked("How high?", later))
        assertEquals(emptySet(), asked("How high?"))
    }

    @Test
    fun wordsThatNameAGaugeTheCarDoesNotReportShowNoOtherGauge() {
        val noFuelLevel = live.copy(series = live.series.filter { it.name != "fuel level" })
        assertEquals(emptySet(), asked("How much is in the tank?", hotTalk, noFuelLevel))
    }

    @Test
    fun aGaugeTheCarLacksCountsAsAskedAbout() {
        val lacksFuelLevel = LiveWindow(live.at, LiveState.Sampling(listOf("fuel level")), live.series.filter { it.name != "fuel level" })
        assertEquals(setOf("fuel level"), asked("How much is in the tank?", live = lacksFuelLevel))
        assertEquals(names.toSet(), asked("What are the readings?", live = lacksFuelLevel))
    }

    @Test
    fun wordsThatAskForNoReadingAndTurnsWithNoWordsShowNoNumber() {
        assertEquals(emptySet(), asked("Okay, what should I do?", hotTalk))
        assertEquals(emptySet(), asked(null, hotTalk))
    }
}
