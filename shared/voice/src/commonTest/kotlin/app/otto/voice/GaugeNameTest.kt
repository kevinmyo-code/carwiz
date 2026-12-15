package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class GaugeNameTest {
    private fun series(name: String) = LiveSeries(name, "", 0, listOf(LivePoint.Value(secondsIn(9), 1.0)))

    private val live = LiveWindow(
        secondsIn(10),
        LiveState.Sampling(emptyList()),
        listOf("engine speed", "engine load", "coolant temperature", "intake air temperature", "short term fuel trim bank 1", "long term fuel trim bank 1").map(::series),
    )

    private fun named(words: String) = GaugeLook.named(live, words)?.name

    @Test
    fun aShortNameFindsItsValueAndNotEngineSpeed() {
        assertEquals("coolant temperature", named("How's my coolant temp?"))
        assertEquals("coolant temperature", named("Is the coolant OK?"))
    }

    @Test
    fun theFullNameFindsItsValue() {
        assertEquals("long term fuel trim bank 1", named("What did the long term fuel trim do?"))
        assertEquals("engine speed", named("Check the engine speed for me."))
    }

    @Test
    fun wordsThatFitTwoValuesEquallyShowNoGauge() {
        assertEquals(null, named("How's the engine?"))
        assertEquals(null, named("What's the temperature?"))
    }

    @Test
    fun wordsThatNameNoValueShowNoGauge() {
        assertEquals(null, named("How's my RPM?"))
        assertEquals(null, named("How did that feel?"))
    }

    @Test
    fun aValueWithNoReadingIsNeverPicked() {
        val unread = live.copy(series = listOf(series("engine speed"), LiveSeries("coolant temperature", "°C", 0, listOf(LivePoint.Failed(secondsIn(9), "NO DATA")))))
        assertEquals(null, GaugeLook.named(unread, "coolant temp"))
    }
}
