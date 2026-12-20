package app.otto.voice

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class CallCardsTest {
    private val sampling = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(engineSpeed(9 to 800.0), coolant(2 to 88.0, 6 to 96.0, 9 to 92.0)))
    private val catalyst = CallCard.TroubleCode("P0420", "Catalyst efficiency below threshold, bank 1")
    private val summarize = ModelEvent.ToolCall(OttoTool.SummarizeLiveData.toolName, mapOf(OttoTool.SECONDS_ARGUMENT to "30"))
    private val log = listOf(
        ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-11-02")), Miles(41_000), EntrySource.Call),
        ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate.parse("2026-06-14")), null, EntrySource.App),
    )
    private val gtiWithALog = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = log))
    private val onTheGti = CarOnCall(gtiWithALog, CardOwner.of(gtiWithALog))

    @Test
    fun askingForTheServiceHistoryShowsTheCarsLog() {
        val cards = CallCards()
        cards.userSaid("Can you pull up my Service History?", onTheGti, Units.Metric)
        assertEquals(CallCard.ServiceHistory(log, Units.Metric), cards.deck.value.shown)
    }

    @Test
    fun aCarWithNothingLoggedStillShowsAnEmptyServiceHistory() {
        val cards = CallCards()
        cards.userSaid("What's in the maintenance log?", CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode)), Units.UsCustomary)
        assertEquals(CallCard.ServiceHistory(emptyList(), Units.UsCustomary), cards.deck.value.shown)
    }

    @Test
    fun aSentenceThatAsksForNoHistoryShowsNoCard() {
        val cards = CallCards()
        cards.userSaid("I got the oil changed last week.", onTheGti, Units.UsCustomary)
        assertEquals(CardDeck.Empty, cards.deck.value)
    }

    @Test
    fun askingForTheServiceHistoryWithNoCarShowsNoCard() {
        val cards = CallCards()
        cards.userSaid("Show me the service records.", CarOnCall(CarSnapshot.NoCar, CardOwner.NoCar), Units.UsCustomary)
        cards.userSaid("Show me the service records.", CarOnCall(CarSnapshot.Guest(GuestCar.NoDetails), CardOwner.Guest(1)), Units.UsCustomary)
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aMoveToAnotherCarDropsTheServiceHistory() = runTest {
        var car: CarSnapshot = gtiWithALog
        val cards = CallCards()
        backgroundScope.launch { cards.keepFresh({ sampling }, { CardOwner.of(car) }) }
        cards.userSaid("Service history please.", onTheGti, Units.UsCustomary)
        cards.toolRan(summarize, sampling, "coolant temperature")
        car = civicWithTwoCodes.copy(id = CarId("Civic"))
        advanceTimeBy(1_001)
        assertEquals(listOf("coolant temperature"), cards.deck.value.cards.map { it.subject })
    }

    private val onTheCivic = CarOnCall(civicWithAMisfireFrame, CardOwner.of(civicWithAMisfireFrame))

    @Test
    fun ottoAnsweringFromTheSavedFreezeFrameShowsItsValues() {
        val cards = CallCards()
        cards.ottoSaid("When the car stored P0301, it recorded 1726 rpm with the engine warm.", 0, onTheCivic)
        val shown = cards.deck.value.shown
        assertEquals(CallCard.FreezeFrame(misfireFrame), shown)
        assertEquals(listOf("1726 rpm", "181 °F", null), (shown as CallCard.FreezeFrame).frame.values.map { it.readAmount })
    }

    @Test
    fun askingForTheFreezeFrameShowsTheSavedOne() {
        val cards = CallCards()
        cards.userSaid("What's in the freeze-frame?", onTheCivic, Units.UsCustomary)
        assertEquals(CallCard.FreezeFrame(misfireFrame), cards.deck.value.shown)
    }

    @Test
    fun aCodeNamedWithoutWhatTheCarRecordedShowsNoFreezeFrame() {
        val cards = CallCards()
        val said = "P0301 points at cylinder 1."
        cards.ottoSaid(said, 0, onTheCivic)
        cards.heard(said.length)
        assertEquals(listOf("P0301"), cards.deck.value.cards.map { it.subject })
    }

    @Test
    fun talkOfAFreezeFrameShowsNoCardWhenTheCarHasNoneSaved() {
        val cards = CallCards()
        val onTheGti = CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode))
        cards.userSaid("Can you read the freeze frame?", onTheGti, Units.UsCustomary)
        cards.ottoSaid("The freeze frame recorded what the car was doing.", 0, onTheGti)
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun theFreezeFrameTheToolReadStaysWhenOttoTalksAboutIt() {
        val cards = CallCards()
        val read = CallCard.FreezeFrame(misfireFrame.copy(values = misfireFrame.values.take(1)))
        cards.toolShowed(read, onTheCivic.owner)
        cards.ottoSaid("The freeze frame shows it was idling.", 0, onTheCivic)
        assertEquals(listOf<CallCard>(read), cards.deck.value.cards)
    }

    @Test
    fun aMoveToAnotherCarDropsTheFreezeFrame() = runTest {
        var car: CarSnapshot = civicWithAMisfireFrame
        val cards = CallCards()
        backgroundScope.launch { cards.keepFresh({ sampling }, { CardOwner.of(car) }) }
        cards.toolShowed(CallCard.FreezeFrame(misfireFrame), onTheCivic.owner)
        cards.toolRan(summarize, sampling, "coolant temperature")
        car = gtiWithACatalystCode
        advanceTimeBy(1_001)
        assertEquals(listOf("coolant temperature"), cards.deck.value.cards.map { it.subject })
    }

    @Test
    fun aReplyNamingAStoredCodeShowsItsCardWithTheMeaningFromTheCarFacts() {
        val cards = CallCards()
        cards.heardSaying("You have P0420. It means the engine is about to explode.", CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode)))
        assertEquals(listOf<CallCard>(catalyst), cards.deck.value.cards)
        assertEquals(catalyst, cards.deck.value.shown)
    }

    @Test
    fun aCodeTheCarHoldsOnlyAsPendingShowsAPendingCard() {
        val pending = gtiWithACatalystCode.copy(codes = listOf(CarCode("P0420", catalyst.meaning, pendingOnly = true)))
        val cards = CallCards()
        cards.heardSaying("P0420 is pending.", CarOnCall(pending, CardOwner.of(pending)))
        assertEquals(catalyst.copy(pendingOnly = true), cards.deck.value.shown)
    }

    @Test
    fun aReplyWithNoStoredCodeShowsNoCard() {
        val cards = CallCards()
        cards.heardSaying("Glad to help. P0300 is not on your car.", CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode)))
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun aLiveToolResultShowsAGaugeForTheValueTheUserNamed() {
        val cards = CallCards()
        cards.toolRan(summarize, sampling, "How did the coolant temperature move on that drive?")
        assertEquals(CallCard.Gauge("coolant temperature", GaugeReading.Read("92", "°C", "88", "96", 0.5)), cards.deck.value.shown)
    }

    @Test
    fun aLiveToolResultWithNoValueNamedShowsNoGauge() {
        val cards = CallCards()
        cards.toolRan(summarize, sampling, "How did that feel?")
        assertEquals(CardDeck.Empty, cards.deck.value)
    }

    @Test
    fun aToolThatReadsNoLiveDataShowsNoGauge() {
        val cards = CallCards()
        cards.toolRan(ModelEvent.ToolCall(OttoTool.ReadFreezeFrame.toolName, emptyMap()), sampling, "What was the coolant temperature?")
        assertEquals(CardDeck.Empty, cards.deck.value)
    }

    @Test
    fun aGaugeWhoseNewestReadFailedReadsAsNotRead() {
        val failed = LiveSeries("coolant temperature", "°C", 0, listOf(LivePoint.Value(secondsIn(8), 92.0), LivePoint.Failed(secondsIn(9), "NO DATA")))
        assertEquals(GaugeReading.NotRead, GaugeLook.of(sampling.copy(series = listOf(failed)), "coolant temperature"))
    }

    @Test
    fun aGaugeWhoseNewestValueIsStaleReadsAsNotRead() {
        assertEquals(GaugeReading.NotRead, GaugeLook.of(sampling.copy(at = secondsIn(20)), "coolant temperature"))
        assertEquals("92", (GaugeLook.of(sampling.copy(at = secondsIn(14)), "coolant temperature") as GaugeReading.Read).value)
    }

    @Test
    fun aSlowSweepWaitsTwoSweepsLongerBeforeAValueReadsAsNotRead() {
        val slow = sampling.copy(at = secondsIn(20), sweepTook = 3.seconds)
        assertEquals("92", (GaugeLook.of(slow, "coolant temperature") as GaugeReading.Read).value)
        assertEquals(GaugeReading.NotRead, GaugeLook.of(slow.copy(at = secondsIn(21)), "coolant temperature"))
    }

    @Test
    fun aGaugeForACarThatStoppedAnsweringReadsAsNotRead() {
        assertEquals(GaugeReading.NotRead, GaugeLook.of(sampling.copy(state = LiveState.CarSilent("NO DATA")), "coolant temperature"))
    }

    @Test
    fun aSingleReadingDoesNotFillTheWholeBar() {
        val one = sampling.copy(series = listOf(coolant(9 to 92.0)))
        assertEquals(0.5, (GaugeLook.of(one, "coolant temperature") as GaugeReading.Read).fill)
    }

    @Test
    fun aNewCardGoesToTheFrontAndAnEarlierCodeComesBackWithoutACopyOrANewShow() {
        val cards = CallCards()
        cards.heardSaying("You have P0420.", CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode)))
        cards.toolRan(summarize, sampling, "coolant temperature")
        assertEquals(1, cards.deck.value.front)
        cards.heardSaying("Back to P0420.", CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode)))
        assertEquals(listOf("P0420", "coolant temperature"), cards.deck.value.cards.map { it.subject })
        assertEquals(catalyst, cards.deck.value.shown)
        assertEquals(2, cards.deck.value.shows)
    }

    @Test
    fun aRepeatedGaugeIsANewShowButARepeatedCodeIsNot() {
        val cards = CallCards()
        val gti = CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode))
        cards.heardSaying("You have P0420.", gti)
        cards.toolRan(summarize, sampling, "coolant temperature")
        cards.toolRan(summarize, sampling, "coolant temperature")
        assertEquals(3, cards.deck.value.shows)
        cards.heardSaying("Back to P0420.", gti)
        assertEquals(3, cards.deck.value.shows)
    }

    @Test
    fun aMoveToAnotherCarClearsTheCodeCardsButKeepsTheGauges() {
        val cards = CallCards()
        cards.heardSaying("You have P0420.", CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode)))
        cards.toolRan(summarize, sampling, "coolant temperature")
        cards.heardSaying("Sure, let's look at your friend's car.", CarOnCall(CarSnapshot.Guest(GuestCar.NoDetails), CardOwner.Guest(1)))
        assertEquals(listOf("coolant temperature"), cards.deck.value.cards.map { it.subject })
        assertEquals(0, cards.deck.value.front)
    }

    @Test
    fun aCarPickedMidCallClearsTheCodeCardsWithinASecond() = runTest {
        var car: CarSnapshot = gtiWithACatalystCode
        val cards = CallCards()
        backgroundScope.launch { cards.keepFresh({ sampling }, { CardOwner.of(car) }) }
        cards.heardSaying("You have P0420.", CarOnCall(car, CardOwner.of(car)))
        car = civicWithTwoCodes.copy(id = CarId("Civic"))
        advanceTimeBy(999)
        assertEquals(listOf<CallCard>(catalyst), cards.deck.value.cards)
        advanceTimeBy(2)
        assertEquals(emptyList(), cards.deck.value.cards)
        assertEquals(null, cards.deck.value.shown)
    }

    @Test
    fun aGaugeCardFollowsTheLiveDataEachSecond() = runTest {
        var live = sampling
        val cards = CallCards()
        backgroundScope.launch { cards.keepFresh({ live }, { CardOwner.of(gtiWithACatalystCode) }) }
        cards.toolRan(summarize, live, "coolant temperature")
        live = LiveWindow(secondsIn(11), live.state, listOf(coolant(2 to 88.0, 6 to 96.0, 9 to 92.0, 10 to 100.0)))
        advanceTimeBy(999)
        assertEquals("92", ((cards.deck.value.shown as CallCard.Gauge).reading as GaugeReading.Read).value)
        advanceTimeBy(2)
        assertEquals(GaugeReading.Read("100", "°C", "88", "100", 1.0), (cards.deck.value.shown as CallCard.Gauge).reading)
    }

    @Test
    fun anEndedCallMarksItsGaugesEndedAndKeepsItsCodes() {
        val cards = CallCards()
        cards.heardSaying("You have P0420.", CarOnCall(gtiWithACatalystCode, CardOwner.of(gtiWithACatalystCode)))
        cards.toolRan(summarize, sampling, "coolant temperature")
        cards.ended()
        assertEquals(listOf(catalyst, CallCard.Gauge("coolant temperature", GaugeReading.CallEnded)), cards.deck.value.cards)
    }

    @Test
    fun theRefreshReadsOnlyTheCarsOwnerNeverItsSnapshot() = runTest {
        val garage = object : CarTools by FakeCarTools(snapshot = gtiWithACatalystCode) {
            var snapshots = 0

            override fun car(): CarSnapshot = gtiWithACatalystCode.also { snapshots++ }

            override fun cardOwner(): CardOwner = CardOwner.Own(CarId("GTI"))
        }
        val tools = CallCarTools(garage, noGuestReads, { TimeZone.UTC })
        val before = garage.snapshots
        backgroundScope.launch { CallCards().keepFresh(tools::live, tools::cardOwner) }
        advanceTimeBy(5_001)
        assertEquals(before, garage.snapshots)
    }

    @Test
    fun aCodeHeardAfterTheCarChangedMidTurnStaysOffTheNewCarsDeck() = runTest {
        val fine = "Your coolant looks fine. "
        var car: CarSnapshot = gtiWithACatalystCode
        val cards = CallCards()
        backgroundScope.launch { cards.keepFresh({ sampling }, { CardOwner.of(car) }) }
        cards.ottoSaid("${fine}Your GTI has P0420 stored.", 0, CarOnCall(car, CardOwner.of(car)))
        cards.heard(fine.length)
        car = civicWithTwoCodes.copy(id = CarId("Civic"))
        advanceTimeBy(1_001)
        cards.heard("${fine}Your GTI has P0420 stored.".length)
        assertEquals(emptyList(), cards.deck.value.cards)
    }
}
