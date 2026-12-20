package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.CarId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GuestCardsTest {
    private val misfire = CarCode("P0300", "Random/multiple cylinder misfire detected")
    private val scan = GuestScan(
        at = Instant.parse("2026-12-14T15:00:00Z"),
        decoded = CarDetails("Chrysler", "Pacifica", 2019, null, null),
        codes = listOf(misfire),
        notRead = emptyList(),
        frame = StoredFrame.Unavailable("not read"),
        odometerKilometres = Measured.Failed("the car does not report its odometer"),
    )
    private val pacifica = GuestCar(CarDetails("Chrysler", "Pacifica", 2019, null, null), GuestReason.Friend, scan)
    private val issues = KnownIssues(FakeVehicleKnowledge())

    private val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())

    private fun switchTo(make: String, model: String) = ModelEvent.ToolCall("use_another_car", mapOf("make" to make, "model" to model, "reason" to "friend"))

    @Test
    fun aCodeFromTheGuestCarsScanShowsItsCard() {
        val cards = CallCards()
        cards.heardSaying("Your friend's Pacifica has P0300 stored.", CarOnCall(CarSnapshot.Guest(pacifica), CardOwner.Guest(1)))
        assertEquals(CallCard.TroubleCode("P0300", misfire.meaning), cards.deck.value.shown)
    }

    @Test
    fun readingTheGuestCarsFreezeFrameCarriesItsCard() = runTest {
        val tools = CallCarTools(FakeCarTools(snapshot = gtiWithACatalystCode), FakeGuestReads(GuestRead.Read(scan.copy(frame = misfireFrame))), { TimeZone.UTC })
        tools.run(switchTo("Chrysler", "Pacifica"), issues)
        tools.run(connect, issues)
        assertEquals(CallCard.FreezeFrame(misfireFrame), tools.run(ModelEvent.ToolCall("read_freeze_frame", emptyMap()), issues).cards.single())
    }

    @Test
    fun ottoTalkingAboutTheGuestCarsSavedFreezeFrameShowsIt() {
        val cards = CallCards()
        cards.ottoSaid("Its freeze frame shows 1726 rpm.", 0, CarOnCall(CarSnapshot.Guest(pacifica.copy(scan = scan.copy(frame = misfireFrame))), CardOwner.Guest(1)))
        assertEquals(CallCard.FreezeFrame(misfireFrame), cards.deck.value.shown)
    }

    @Test
    fun aGuestCarWithNoScanNamesNoCode() {
        assertEquals(emptyList(), CodeMention.named("P0300 is a misfire code.", CarSnapshot.Guest(pacifica.copy(scan = null))))
    }

    @Test
    fun eachGuestCarIsItsOwnOwnerAndTheGarageCarIsAnother() = runTest {
        val tools = CallCarTools(FakeCarTools(snapshot = gtiWithACatalystCode), noGuestReads, { TimeZone.UTC })
        assertEquals(CardOwner.Own(CarId("GTI")), tools.cardOwner())
        tools.run(switchTo("Chrysler", "Pacifica"), issues)
        val firstGuest = tools.cardOwner()
        tools.run(ModelEvent.ToolCall("use_another_car", mapOf("year" to "2019")), issues)
        assertEquals(firstGuest, tools.cardOwner())
        tools.run(switchTo("Ford", "Focus"), issues)
        val secondGuest = tools.cardOwner()
        tools.run(ModelEvent.ToolCall("use_garage_car", emptyMap()), issues)
        assertEquals(listOf(CardOwner.Guest(1), CardOwner.Guest(2), CardOwner.Own(CarId("GTI"))), listOf(firstGuest, secondGuest, tools.cardOwner()))
    }

    @Test
    fun aSecondReadOfTheSameGuestCarIsANewOwner() = runTest {
        val reads = FakeGuestReads(GuestRead.Read(scan))
        val tools = CallCarTools(FakeCarTools(snapshot = gtiWithACatalystCode), reads, { TimeZone.UTC })
        tools.run(switchTo("Chrysler", "Pacifica"), issues)
        tools.run(connect, issues)
        val firstRead = tools.cardOwner()
        reads.next = GuestRead.Read(scan.copy(codes = emptyList()))
        tools.run(connect, issues)
        assertEquals(listOf(CardOwner.Guest(1), CardOwner.Guest(2)), listOf(firstRead, tools.cardOwner()))
    }

    @Test
    fun aSecondReadDropsTheFirstReadsCodeCards() = runTest {
        val reads = FakeGuestReads(GuestRead.Read(scan))
        val tools = CallCarTools(FakeCarTools(snapshot = gtiWithACatalystCode), reads, { TimeZone.UTC })
        val cards = CallCards()
        tools.run(switchTo("Chrysler", "Pacifica"), issues)
        tools.run(connect, issues)
        cards.heardSaying("It has P0300.", tools.onCall())
        reads.next = GuestRead.Read(scan.copy(codes = emptyList()))
        tools.run(connect, issues)
        cards.heardSaying("The codes are gone now.", tools.onCall())
        assertEquals(emptyList(), cards.deck.value.cards)
    }

    @Test
    fun theCarAndTheOwnerOnACallAlwaysAgree() = runTest {
        val tools = CallCarTools(FakeCarTools(snapshot = gtiWithACatalystCode), noGuestReads, { TimeZone.UTC })
        assertEquals(CarOnCall(gtiWithACatalystCode, CardOwner.Own(CarId("GTI"))), tools.onCall())
        tools.run(switchTo("Chrysler", "Pacifica"), issues)
        val guest = tools.onCall()
        assertIs<CarSnapshot.Guest>(guest.car)
        assertEquals(CardOwner.Guest(1), guest.owner)
    }

    @Test
    fun aGuestCarHeardAgainIsTheSameCarOnlyWhenItsMakeAndModelMatch() {
        val before = pacifica.copy(scan = null)
        fun heard(make: String, model: String) =
            GuestCarArguments.heard(mapOf("make" to make, "model" to model), before, scan.at, TimeZone.UTC) as HeardGuest.Car
        assertTrue(heard("chrysler", "Pacifica").sameCar)
        assertFalse(heard("Ford", "Focus").sameCar)
        assertTrue((GuestCarArguments.heard(mapOf("year" to "2019"), before, scan.at, TimeZone.UTC) as HeardGuest.Car).sameCar)
    }

    @Test
    fun movingToAnotherGuestDropsTheFirstGuestsCodeCards() {
        val cards = CallCards()
        cards.heardSaying("It has P0300.", CarOnCall(CarSnapshot.Guest(pacifica), CardOwner.Guest(1)))
        cards.heardSaying("Now the Focus.", CarOnCall(CarSnapshot.Guest(GuestCar.NoDetails), CardOwner.Guest(2)))
        assertEquals(emptyList(), cards.deck.value.cards)
    }
}
