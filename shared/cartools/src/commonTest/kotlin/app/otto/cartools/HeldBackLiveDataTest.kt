package app.otto.cartools

import app.otto.voice.AdapterReads
import app.otto.voice.LivePoint
import app.otto.voice.LiveSeries
import app.otto.voice.LiveState
import app.otto.voice.LiveWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TestTimeSource

class HeldBackLiveDataTest {
    private val at = TestTimeSource().markNow()
    private val sampling = LiveState.Sampling(notSupported = emptyList())
    private val coolant = LiveSeries("coolant temperature", "°C", 0, listOf(LivePoint.Value(at, 116.0)))

    private fun live(state: LiveState) = LiveWindow(at, state, listOf(coolant))

    @Test
    fun valuesFromThisCarACarWithNoVinOrTheFirstCarAreGiven() {
        listOf(AdapterReads.ThisCar, AdapterReads.NoVin, AdapterReads.NewCar, null).forEach { assertEquals(live(sampling), live(sampling).unlessHeldBack(it), "$it") }
    }

    @Test
    fun valuesFromAnotherCarAreHeldBackAndTheCarIsNamed() {
        val accord = AdapterReads.GarageCar("Accord")
        assertEquals(LiveWindow(at, LiveState.InAnotherCar(accord), emptyList()), live(sampling).unlessHeldBack(accord))
    }

    @Test
    fun valuesReadBeforeTheAppKnowsTheCarCountAsStillStarting() {
        assertEquals(LiveWindow(at, LiveState.Starting, emptyList()), live(sampling).unlessHeldBack(AdapterReads.NotReadYet))
        assertEquals(LiveWindow(at, LiveState.NothingSupported, emptyList()), live(LiveState.NothingSupported).unlessHeldBack(AdapterReads.NotReadYet))
    }
}
