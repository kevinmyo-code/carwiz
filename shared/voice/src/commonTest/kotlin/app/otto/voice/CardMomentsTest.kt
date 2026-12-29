package app.otto.voice

import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.model.ServiceDue
import app.otto.model.ServiceEntry
import app.otto.model.ServiceItem
import app.otto.model.ServiceWork
import app.otto.model.Units
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class CardMomentsTest {
    private val cards = CallCards()
    private val oil = ServiceEntry(ServiceWork.Listed(ServiceItem.OilChange), DoneWhen.On(LocalDate.parse("2026-01-09")), Miles(118_400), EntrySource.Call)
    private val tires = ServiceEntry(ServiceWork.Listed(ServiceItem.TireRotation), DoneWhen.On(LocalDate.parse("2025-07-02")), null, EntrySource.App)
    private val oilDue = ServiceDue.NotDue(ServiceItem.OilChange, Miles(5_000), null)
    private val gti = gtiWithACatalystCode.copy(setup = gtiWithACatalystCode.setup.copy(log = listOf(tires), due = listOf(oilDue)))
    private val oilLogged = gti.copy(setup = gti.setup.copy(log = listOf(tires, oil)))
    private val still = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(engineSpeed(8 to 0.0, 9 to 0.0)))
    private val shown get() = cards.deck.value.shown

    private fun TestScope.otto(tools: CarTools, vararg rounds: List<ModelEvent>) = ModelAndTools(
        FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList()),
        tools,
        KnownIssues(FakeVehicleKnowledge()),
        FakeMemory(),
        TurnTimer(testScheduler.timeSource, RecordedMarks()),
        unusedConsultant,
        {},
        SaveConfirmations(Random(1)),
        unusedFeedback,
        { TimeZone.UTC },
        cards = cards,
    )

    private suspend fun ModelAndTools.heardAnswer(words: String) {
        val turn = ModelMessage.UserSaid(words)
        played(turn, answer(turn).words().joinToString("").length)
    }

    private fun call(tool: OttoTool) = listOf(ModelEvent.ToolCall(tool.toolName, emptyMap()))

    @Test
    fun loggingAServiceBringsUpTheLogbookWithTheNewEntryLit() = runTest {
        val tools = FakeCarTools(mapOf(OttoTool.LogService.toolName to "Saved."), gti, carAfter = mapOf(OttoTool.LogService.toolName to oilLogged))
        otto(tools, call(OttoTool.LogService), listOf(ModelEvent.Text("Got it. Your next oil change is due in 5,000 miles."))).heardAnswer("I just changed the oil, at 118,400 miles.")
        assertEquals(listOf<CallCard>(CallCard.ServiceHistory(listOf(oil, tires), Units.UsCustomary, lit = 1)), cards.deck.value.cards)
    }

    @Test
    fun aToolThatChangesNothingBringsUpNoCard() = runTest {
        val tools = FakeCarTools(mapOf(OttoTool.LogService.toolName to "Not saved."), gti)
        otto(tools, call(OttoTool.LogService), listOf(ModelEvent.Text("How many miles?"))).heardAnswer("I changed the oil.")
        assertEquals(CardDeck.Empty.cards, cards.deck.value.cards)
    }

    @Test
    fun anotherCarOnTheAdapterBringsUpThatCarWithItsCodes() = runTest {
        val civic = civicWithTwoCodes.copy(id = CarId("Civic"))
        val tools = FakeCarTools(mapOf(OttoTool.ConnectAdapter.toolName to "Connected."), gti, carAfter = mapOf(OttoTool.ConnectAdapter.toolName to civic))
        otto(tools, call(OttoTool.ConnectAdapter), listOf(ModelEvent.Text("That's the Civic."))).heardAnswer("It's plugged in.")
        val card = assertIs<CallCard.Facts>(shown)
        assertEquals(FactTopic.Car to civic.details.spoken, card.topic to card.title)
        assertEquals(CardLine.Fact("Trouble codes", civic.codes.orEmpty().joinToString { it.code }), card.lines.last())
    }

    @Test
    fun theCarCardSaysNoneOnlyWhenTheStoredAndThePendingCodesWereRead() {
        fun codes(car: CarSnapshot) = (CarCards.ofCar(car, Units.UsCustomary) as CallCard.Facts).lines.last()
        val clean = gtiWithACatalystCode.copy(codes = emptyList())
        assertEquals(CardLine.Fact("Trouble codes", "None"), codes(clean))
        assertEquals(CardLine.Fact("Trouble codes", "None"), codes(clean.copy(notRead = listOf("permanent codes (no data)"))))
        assertEquals(CardLine.Fact("Trouble codes", "Not fully read"), codes(clean.copy(notRead = listOf("VIN, pending codes (no data)"))))
        assertEquals(CardLine.Fact("Trouble codes", "P0420"), codes(gtiWithACatalystCode.copy(notRead = listOf("pending codes (no data)"))))
    }

    @Test
    fun ottoNamingZeroRpmBringsUpTheEngineSpeedOnceItIsHeard() = runTest {
        val tools = FakeCarTools(snapshot = gti, window = still)
        val why = ModelMessage.UserSaid("It cranks but won't start.")
        val otto = otto(tools, listOf(ModelEvent.Text("While you crank, the car reads zero RPM.")))
        val said = otto.answer(why).words().joinToString("")
        otto.played(why, said.length - 8)
        assertEquals(null, shown)
        otto.played(why, said.length)
        assertEquals(0.0, assertIs<GaugeReading.Read>(assertIs<CallCard.Gauge>(shown).reading).fill)
    }

    @Test
    fun ottoNamingThePetrolLevelBringsUpTheFuelLevel() = runTest {
        val fuel = LiveSeries("fuel level", "%", 0, listOf(LivePoint.Value(secondsIn(9), 40.0)))
        val tools = FakeCarTools(snapshot = gti, window = still.copy(series = still.series + fuel))
        otto(tools, listOf(ModelEvent.Text("Your petrol level is at 40 percent."))).heardAnswer("Can I make it home?")
        assertEquals("fuel level", assertIs<CallCard.Gauge>(shown).name)
    }

    @Test
    fun askingForThePetrolLevelBringsUpTheFuelLevel() {
        val fuel = LiveSeries("fuel level", "%", 0, listOf(LivePoint.Value(secondsIn(9), 40.0)))
        assertEquals(fuel, GaugeLook.named(still.copy(series = still.series + fuel), "How is my petrol level?"))
    }

    @Test
    fun aVoiceChangeDuringTheCallReachesTheCardsOnTheNextTurn() {
        var voice = OttoVoice.Standard
        val spoken = CallCards { voice }
        spoken.turnStarted()
        voice = OttoVoice.Singaporean
        spoken.turnStarted()
        assertEquals(OttoVoice.Singaporean, spoken.deck.value.voice)
    }

    @Test
    fun cutOffBeforeTheAdviceIsHeardShowsNoUpcomingService() = runTest {
        val tools = FakeCarTools(snapshot = gti)
        val turn = ModelMessage.UserSaid("Anything else?")
        val otto = otto(tools, listOf(ModelEvent.Text("All good here. Your oil change is due in 5,000 miles.")))
        otto.answer(turn).words()
        otto.played(turn, 14)
        assertEquals(null, shown)
    }

    private fun clearing(sent: ClearSent) = object : CarTools by FakeCarTools(snapshot = gti, adapter = AdapterSeen.ConnectedNow("OBDLink CX")) {
        override suspend fun clearCheck() = ClearStart.Ready(listOf("P0420"))

        override suspend fun clearCodes() = ClearOutcome.Sent(sent)
    }

    @Test
    fun clearedCodesLeaveTheDeckForACardThatSaysSo() = runTest {
        val otto = otto(clearing(ClearSent.Cleared), call(OttoTool.ClearCodes))
        cards.toolShowed(CallCard.Facts(FactTopic.Car, "GTI", listOf(CardLine.Fact("Trouble codes", "P0420"))), CardOwner.of(gti))
        otto.heardAnswer("Can you clear the code?")
        assertEquals("P0420", assertIs<CallCard.TroubleCode>(shown).code)
        otto.heardAnswer("Yes.")
        assertEquals(listOf<CallCard>(CallCard.Facts(FactTopic.CodesCleared, "Cleared", listOf(CardLine.Fact("P0420", "Cleared")))), cards.deck.value.cards)
    }

    @Test
    fun aCodeThatComesBackStaysAndSaysStillStored() = runTest {
        val otto = otto(clearing(ClearSent.CameBack(listOf("P0420"))), call(OttoTool.ClearCodes))
        otto.heardAnswer("Can you clear the code?")
        otto.heardAnswer("Yes.")
        assertEquals(2, cards.deck.value.cards.size)
        assertEquals(listOf<CardLine>(CardLine.Fact("P0420", "Still stored")), assertIs<CallCard.Facts>(shown).lines)
    }

    @Test
    fun openingWithARepairQuestionBringsUpTheOpenProblem() = runTest {
        val repaired = gti.copy(setup = gti.setup.copy(repairToAsk = RepairDone(RepairKind.IgnitionCoil)))
        otto(FakeCarTools(snapshot = repaired)).opening()
        assertEquals(FactTopic.OpenProblem, assertIs<CallCard.Facts>(shown).topic)
    }

    @Test
    fun aLookUpThatEndsAfterTheCallMovedCarsShowsNoCard() {
        val civic = CarOnCall(civicWithTwoCodes, CardOwner.of(civicWithTwoCodes.copy(id = CarId("Civic"))))
        assertEquals(false, CarCards.fits(OttoTool.LookUpKnownIssues, CarOnCall(gti, CardOwner.of(gti)), civic))
    }

    @Test
    fun theAdapterDoesNotTakeCreditForAnEntryLoggedBesideIt() {
        val owner = CardOwner.of(gti)
        assertEquals(null, CarCards.changed(OttoTool.ConnectAdapter, CarOnCall(gti, owner), CarOnCall(oilLogged, owner), Units.UsCustomary))
    }

    @Test
    fun aClearThatNeverReachedTheCarShowsNoClearedCard() {
        assertEquals(null, ClearedCard.of(listOf("P0420"), ClearOutcome.Stopped(ClearStop.entries.first())))
    }
}
