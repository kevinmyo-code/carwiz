package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class CallCardsTest {
    private val sampling = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(coolant(2 to 88.0, 6 to 96.0, 9 to 92.0)))
    private val catalyst = CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1")

    private fun codeCard(code: String) = mapOf(CardKind.KIND_ARGUMENT to "trouble_code", CardKind.SUBJECT_ARGUMENT to code)

    private fun gaugeCard(name: String) = mapOf(CardKind.KIND_ARGUMENT to "live_gauge", CardKind.SUBJECT_ARGUMENT to name)

    @Test
    fun aCodeCardTakesItsMeaningFromTheCarFactsNotFromTheModel() {
        val cards = CallCards()
        val told = cards.show(codeCard("p0420") + ("meaning" to "Engine about to explode"), gtiWithACatalystCode, sampling)
        assertEquals(CardDeck(listOf(catalyst), front = 0, shows = 1), cards.deck.value)
        assertEquals("The card for P0420 is on the user's screen. It shows only what the car reported.", told)
    }

    @Test
    fun aCodeTheCarDoesNotHoldShowsNoCardAndSaysWhichCodesItHas() {
        val cards = CallCards()
        val told = cards.show(codeCard("P0300"), gtiWithACatalystCode, sampling)
        assertEquals(CardDeck.Empty, cards.deck.value)
        assertEquals("No card: P0300 is not among the car's trouble codes. The car has: P0420 (Catalyst efficiency below threshold, bank 1).", told)
    }

    @Test
    fun aCarWithNoScanShowsNoCodeCard() {
        val cards = CallCards()
        val told = cards.show(codeCard("P0420"), gtiNotSetUp, sampling)
        assertEquals(CardDeck.Empty, cards.deck.value)
        assertEquals("No card: the car facts hold no read of this car's trouble codes.", told)
    }

    @Test
    fun aGaugeCardShowsTheNewestValueAndTheRangeSeenFromTheLiveData() {
        val cards = CallCards()
        cards.show(gaugeCard("Coolant Temperature"), gtiWithACatalystCode, sampling)
        assertEquals(CallCard.Gauge("coolant temperature", GaugeReading.Read("92", "°C", "88", "96", 0.5)), cards.deck.value.shown)
    }

    @Test
    fun aGaugeForACarThatStoppedAnsweringReadsAsNotRead() {
        val cards = CallCards()
        cards.show(gaugeCard("coolant temperature"), gtiWithACatalystCode, sampling.copy(state = LiveState.CarSilent("NO DATA")))
        assertEquals(CallCard.Gauge("coolant temperature", GaugeReading.NotRead), cards.deck.value.shown)
    }

    @Test
    fun aValueTheLiveDataDoesNotHoldShowsNoCard() {
        val cards = CallCards()
        val told = cards.show(gaugeCard("boost pressure"), gtiWithACatalystCode, sampling)
        assertEquals(CardDeck.Empty, cards.deck.value)
        assertEquals("No card: the live data has no value named boost pressure. It has: coolant temperature.", told)
    }

    @Test
    fun anUnknownKindShowsNoCard() {
        val cards = CallCards()
        val told = cards.show(mapOf(CardKind.KIND_ARGUMENT to "picture", CardKind.SUBJECT_ARGUMENT to "catalytic converter"), gtiWithACatalystCode, sampling)
        assertEquals(CardDeck.Empty, cards.deck.value)
        assertEquals("No card: kind must be trouble_code or live_gauge.", told)
    }

    @Test
    fun aNewCardGoesToTheFrontAndAnEarlierSubjectComesBackWithoutACopy() {
        val cards = CallCards()
        cards.show(codeCard("P0420"), gtiWithACatalystCode, sampling)
        cards.show(gaugeCard("coolant temperature"), gtiWithACatalystCode, sampling)
        assertEquals(1, cards.deck.value.front)
        cards.show(codeCard("P0420"), gtiWithACatalystCode, sampling)
        assertEquals(listOf("P0420", "coolant temperature"), cards.deck.value.cards.map { it.subject })
        assertEquals(catalyst, cards.deck.value.shown)
        assertEquals(3, cards.deck.value.shows)
    }

    @Test
    fun aGaugeCardFollowsTheLiveDataEachSecond() = runTest {
        var live = sampling
        val cards = CallCards()
        backgroundScope.launch { cards.keepFresh { live } }
        cards.show(gaugeCard("coolant temperature"), gtiWithACatalystCode, live)
        runCurrent()
        live = LiveWindow(secondsIn(11), live.state, listOf(coolant(2 to 88.0, 6 to 96.0, 9 to 92.0, 10 to 100.0)))
        advanceTimeBy(999)
        assertEquals("92", (cards.deck.value.shown as CallCard.Gauge).reading.let { (it as GaugeReading.Read).value })
        advanceTimeBy(2)
        assertEquals(GaugeReading.Read("100", "°C", "88", "100", 1.0), (cards.deck.value.shown as CallCard.Gauge).reading)
    }

    @Test
    fun aDeckWithNoGaugeIsNeverRefreshed() = runTest {
        val cards = CallCards()
        var reads = 0
        backgroundScope.launch { cards.keepFresh { reads++.let { sampling } } }
        cards.show(codeCard("P0420"), gtiWithACatalystCode, sampling)
        advanceTimeBy(5_000)
        assertEquals(0, reads)
        assertTrue(cards.deck.value.shown is CallCard.TroubleCode)
    }
}
